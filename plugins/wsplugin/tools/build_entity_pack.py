#!/usr/bin/env python3
"""Build the WildSurvival 26.2 resource pack and sampled Blockbench rig manifest.

Usage: python plugins/wsplugin/tools/build_entity_pack.py --output-dir <directory>
"""

from __future__ import annotations

import argparse
from base64 import b64decode
from bisect import bisect_right
from dataclasses import dataclass
import gzip
import hashlib
import json
import math
from pathlib import Path, PurePosixPath
import re
import struct
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo


NS = "wildsurvival"
ASSET_ROOT = f"assets/{NS}"
AXES = ("x", "y", "z")
TICKS_PER_SECOND = 20
UNITS_PER_BLOCK = 16
ZERO = (0.0, 0.0, 0.0)
UNIT = (1.0, 1.0, 1.0)
PNG_PREFIX = "data:image/png;base64,"
PNG_HEADER = b"\x89PNG\r\n\x1a\n"
SOURCE_ONLY = {"player-downed-pose-study"}
HOWLER = "en-d17-01-silence-howler"
SLUG = re.compile(r"[a-z0-9][a-z0-9_-]*")


@dataclass(frozen=True)
class Track:
    times: tuple[float, ...]
    values: tuple[tuple[float, float, float], ...]

    def at(self, time):
        right = bisect_right(self.times, time)
        if right == 0:
            return self.values[0]
        if right == len(self.times):
            return self.values[-1]
        left = right - 1
        weight = (time - self.times[left]) / (self.times[right] - self.times[left])
        return tuple(
            a + (b - a) * weight
            for a, b in zip(self.values[left], self.values[right], strict=True)
        )


@dataclass(frozen=True)
class Bone:
    uuid: str
    parent: str | None
    origin: tuple[float, float, float]
    rotation: tuple[float, float, float]
    cubes: tuple[dict, ...]


@dataclass(frozen=True)
class Part:
    item: str
    bone: str
    from_item: tuple[float, ...]


def load_json(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def json_bytes(value):
    return (json.dumps(value, ensure_ascii=True, separators=(",", ":"), allow_nan=False) + "\n").encode()


def require(condition, message):
    if not condition:
        raise ValueError(message)


def vector(values):
    coords = tuple(float(value) for value in values)
    require(len(coords) == 3 and all(math.isfinite(value) for value in coords), f"Invalid vector {values!r}")
    return coords


def plus(a, b):
    return tuple(x + y for x, y in zip(a, b, strict=True))


def minus(a, b):
    return tuple(x - y for x, y in zip(a, b, strict=True))


def transform(translation=ZERO, rotation=ZERO, scale=UNIT):
    """Row-major TRS. Blockbench Free and Animated Java use Euler ZYX."""
    x, y, z = map(math.radians, rotation)
    cx, cy, cz = map(math.cos, (x, y, z))
    sx, sy, sz = map(math.sin, (x, y, z))
    a, b, c = scale
    tx, ty, tz = translation
    return (
        a * cz * cy, b * (cz * sy * sx - sz * cx), c * (cz * sy * cx + sz * sx), tx,
        a * sz * cy, b * (sz * sy * sx + cz * cx), c * (sz * sy * cx - cz * sx), ty,
        -a * sy, b * cy * sx, c * cy * cx, tz,
        0, 0, 0, 1,
    )


IDENTITY = transform()


def multiply(a, b):
    return tuple(
        a[i] * b[j] + a[i + 1] * b[j + 4] + a[i + 2] * b[j + 8] + a[i + 3] * b[j + 12]
        for i in range(0, 16, 4)
        for j in range(4)
    )


def column_major(matrix):
    # Matrix transforms use blocks. Retain six decimal places and avoid negative zero.
    return [round(matrix[row + column], 6) or 0 for column in range(4) for row in range(0, 16, 4)]


def block_matrix(matrix):
    return tuple(n / UNITS_PER_BLOCK if i < 12 else n for i, n in enumerate(matrix))


def poses(bones, parts, tracks, time):
    worlds = {}
    for bone in bones:
        parent = worlds[bone.parent] if bone.parent else IDENTITY
        bind_position = bone.origin
        position = tracks.get(bone.uuid, {}).get("position")
        rotation = tracks.get(bone.uuid, {}).get("rotation")
        scale = tracks.get(bone.uuid, {}).get("scale")
        bind_rotation = bone.rotation
        if position:
            bind_position = plus(bind_position, position.at(time))
        if rotation:
            bind_rotation = plus(bind_rotation, rotation.at(time))
        scale_values = tuple(value or 0.00001 for value in scale.at(time)) if scale else UNIT
        worlds[bone.uuid] = multiply(parent, transform(bind_position, bind_rotation, scale_values))
    return [column_major(block_matrix(multiply(worlds[part.bone], part.from_item))) for part in parts]


def make_bones(model):
    by_uuid = {element["uuid"]: element for element in model["elements"]}
    nodes = {node["uuid"]: node for node in model.get("groups", [])}
    require(len(by_uuid) == len(model["elements"]), "Duplicate element UUID")
    require(len(nodes) == len(model.get("groups", [])), "Duplicate group UUID")
    bones = []
    linked = set()

    def visit(uuid, parent, parent_origin, outliner, node):
        require(uuid not in linked, f"Duplicate outliner UUID {uuid}")
        linked.add(uuid)
        origin = vector(node.get("origin", ZERO))
        rotation = vector(node.get("rotation", ZERO))
        cuboids = []
        children = []
        for child in outliner:
            if isinstance(child, dict):
                children.append(child)
                continue
            require(child in by_uuid and child not in linked, f"Invalid element UUID {child}")
            linked.add(child)
            element = by_uuid[child]
            kind = element.get("type", "cube")
            require(kind in {"cube", "locator"}, f"Unsupported element type {kind}")
            if kind == "cube" and element.get("export", True):
                cuboids.append(element)
        require(node.get("export", True), f"Unexpected non-exporting group {uuid}")
        bones.append(Bone(uuid, parent, minus(origin, parent_origin), rotation, tuple(cuboids)))
        for child in children:
            child_uuid = child["uuid"]
            require(child_uuid in nodes, f"Unknown group UUID {child_uuid}")
            visit(child_uuid, uuid, origin, child["children"], nodes[child_uuid])

    visit("_root", None, ZERO, model["outliner"], {})
    require(linked - {"_root"} == by_uuid.keys() | nodes.keys(), "Outliner omits part of the source model")
    return bones


def png_size(data):
    require(len(data) >= 24 and data[:8] == PNG_HEADER and data[12:16] == b"IHDR", "Invalid PNG header")
    return struct.unpack(">II", data[16:24])


def add(files, name, data):
    require(name not in files, f"Duplicate archive path {name}")
    files[name] = data


def textures(model, slug, files, domain):
    texture_ids = {}
    texture_names = {}
    uv_sizes = {}
    for i, texture in enumerate(model["textures"]):
        source = texture["source"]
        require(source.startswith(PNG_PREFIX), f"{slug} needs an embedded PNG texture")
        buffer = b64decode(source.removeprefix(PNG_PREFIX), validate=True)
        width, height = png_size(buffer)
        w = texture.get("uv_width") or model.get("resolution", {}).get("width") or width
        h = texture.get("uv_height") or model.get("resolution", {}).get("height") or height
        require(w > 0 and h > 0, f"Invalid UV size for {slug}")
        # Minecraft 26.2 stitches textures/item into the item-model sprite atlas.
        path = f"item/{domain}/{slug}/texture_{i:02d}"
        add(files, f"{ASSET_ROOT}/textures/{path}.png", buffer)
        texture_ids[texture["uuid"]] = i
        texture_names[f"t{i}"] = f"{NS}:{path}"
        uv_sizes[i] = (w, h)
    require(len(uv_sizes) > 0, f"{slug} has no textures")
    return texture_ids, texture_names, uv_sizes


def native_element(cube, center, coordinate_scale, texture_ids, uv_sizes):
    def normalize(values):
        return [round(8 + (v - c) * coordinate_scale, 6) for v, c in zip(values, center, strict=True)]

    inflate = float(cube.get("inflate", 0))
    lower = tuple(v - inflate for v in vector(cube["from"]))
    upper = tuple(v + inflate for v in vector(cube["to"]))
    require(all(a < b for a, b in zip(lower, upper, strict=True)), f"Non-volumetric cube: {cube['name']}")
    element = {"from": normalize(lower), "to": normalize(upper), "shade": cube.get("shade", True)}
    light = int(cube.get("light_emission", 0))
    require(0 <= light <= 15, f"Invalid light emission in {cube['name']}")
    if light:
        element["light_emission"] = light

    angles = vector(cube.get("rotation", ZERO))
    rescale = cube.get("rescale", False)
    if any(angles) or rescale:
        pivot = normalize(vector(cube["origin"]))
        # 26.2 CuboidRotation.EulerXYZRotation is ZYX, matching these source formats.
        element["rotation"] = dict(zip(AXES, angles, strict=True), origin=pivot)
        if rescale:
            require(sum(value != 0 for value in angles) <= 1, "Multi-axis rescale is not supported")
            axis, angle = next(((axis, angle) for axis, angle in zip(AXES, angles) if angle), ("y", 0))
            element["rotation"] = {"axis": axis, "angle": angle, "origin": pivot, "rescale": True}

    element["faces"] = faces = {}
    for side, face in cube["faces"].items():
        ref = face.get("texture")
        if ref is None:
            continue
        i = ref if isinstance(ref, int) else texture_ids.get(ref)
        require(i in uv_sizes, f"Unknown texture {ref!r} on {cube['name']}.{side}")
        w, h = uv_sizes[i]
        uv = face["uv"]
        require(len(uv) == 4, f"Missing face UV on {cube['name']}.{side}")
        require(all(0 <= value <= maximum for value, maximum in zip(uv, (w, h, w, h), strict=True)),
                f"Out-of-range UV on {cube['name']}.{side}")
        target = {"uv": [round(value * 16 / maximum, 6)
                         for value, maximum in zip(uv, (w, h, w, h), strict=True)], "texture": f"#t{i}"}
        if face.get("rotation"):
            require(face["rotation"] in (90, 180, 270), f"Unsupported face UV rotation {face['rotation']}")
            target["rotation"] = face["rotation"]
        faces[side] = target
    require(faces, f"No drawable faces on {cube['name']}")
    return element


def pack_model(source, files, domain):
    slug = source.stem
    require(SLUG.fullmatch(slug), f"Invalid model resource name {slug}")
    model = load_json(source)
    texture_ids, texture_names, uv_sizes = textures(model, slug, files, domain)
    bones = make_bones(model)
    positions = {}
    parts = []
    for bone in bones:
        parent = positions[bone.parent] if bone.parent else ZERO
        origin = positions[bone.uuid] = plus(parent, bone.origin)
        if not bone.cubes:
            continue
        lower = tuple(min(float(cube["from"][axis]) - float(cube.get("inflate", 0))
                          for cube in bone.cubes) for axis in range(3))
        upper = tuple(max(float(cube["to"][axis]) + float(cube.get("inflate", 0))
                          for cube in bone.cubes) for axis in range(3))
        span = max(minus(upper, lower))
        center = tuple((lo + hi) / 2 for lo, hi in zip(lower, upper, strict=True))
        part_name = f"{domain}/{slug}/part_{len(parts):02d}"
        elements = [native_element(cube, center, 16 / span, texture_ids, uv_sizes) for cube in bone.cubes]
        add(files, f"{ASSET_ROOT}/models/{part_name}.json", json_bytes({
            "ambientocclusion": False,
            "textures": {**texture_names, "particle": "#t0"},
            "elements": elements,
        }))
        add(files, f"{ASSET_ROOT}/items/{part_name}.json", json_bytes({
            "model": {"type": "minecraft:model", "model": f"{NS}:{part_name}"},
        }))
        # The client centers item coordinates and then applies +180° Y in its ItemDisplay renderer.
        # The rightmost -180° here cancels that last rotation with Display context NONE.
        parts.append(Part(f"{NS}:{part_name}", bone.uuid,
                          transform(minus(center, origin), (0, -180, 0), (span, span, span))))
    rest = poses(bones, parts, {}, 0)
    require(parts, f"No renderable parts in {slug}")
    return {
        "parts": [{"item": part.item, "rest": matrix} for part, matrix in zip(parts, rest, strict=True)],
        "clips": clips_from(model, bones, parts),
    }


def clip_track(animator):
    require(not animator.get("rotation_global"), "Global-space animation rotation is unsupported")
    require(not animator.get("quaternion_interpolation"), "Quaternion-interpolated animation is unsupported")
    channels = {}
    for frame in animator.get("keyframes", []):
        channel = frame["channel"]
        require(channel in {"position", "rotation", "scale"}, f"Unsupported animation channel {channel}")
        require(frame.get("interpolation", "linear") == "linear", "Only linear native keyframes are supported")
        require(frame.get("easing", "linear") == "linear", "Only linear native animation easing is supported")
        require(len(frame["data_points"]) == 1, "Discontinuous keyframes are unsupported")
        value = frame["data_points"][0]
        coordinates = vector(value[axis] for axis in AXES)
        time = float(frame["time"])
        require(math.isfinite(time) and time >= 0, f"Invalid keyframe time: {time}")
        channels.setdefault(channel, []).append((time, coordinates))
    tracks = {}
    for channel, frames in channels.items():
        times, values = zip(*sorted(frames, key=lambda frame: frame[0]), strict=True)
        require(len(times) == len(set(times)), f"Duplicate time in {animator['name']}.{channel}")
        tracks[channel] = Track(times, values)
    return tracks


def clips_from(model, bones, parts):
    source = {}
    bone_ids = {bone.uuid for bone in bones}
    for clip in model.get("animations", []):
        name = clip["name"]
        loop = clip["loop"]
        length = float(clip["length"])
        ticks = math.ceil(length * TICKS_PER_SECOND - 1e-8)
        require(name not in source and loop in {"once", "hold", "loop"}, f"Invalid animation {name}")
        require(ticks > 0, f"Invalid length on {name}")
        require(not any(clip.get(field) for field in ("anim_time_update", "start_delay", "loop_delay", "blend_weight")),
                f"Unsupported AnimationClip playback expression in {name}")
        tracks = {}
        for key, animator in clip["animators"].items():
            if not animator.get("keyframes"):
                continue
            kind = animator.get("type")
            require(kind == "bone" and key in bone_ids, f"Unknown animation bone {key} in {name}")
            tracks[key] = clip_track(animator)
        source[name] = {
            "loop": loop,
            "ticks": ticks,
            "frames": [
                poses(bones, parts, tracks, min(length, tick / TICKS_PER_SECOND))
                for tick in range(ticks + 1)
            ],
        }
    return source


def glyph_atlas(source_root, files):
    atlas = load_json(source_root / "entity-glyphs.json")
    content = (source_root / atlas["image"]).read_bytes()
    width, height = png_size(content)
    require((width, height) == (atlas["width"], atlas["height"]), "Atlas PNG dimensions do not match its manifest")
    require(atlas["coordinateOrigin"] == "top-left", "Bitmap font requires a top-left coordinate origin")
    sizes = {(value["width"], value["height"]) for value in atlas["glyphs"].values()}
    require(len(sizes) == 1, "Bitmap atlas must have equally sized cells")
    cell_width, cell_height = sizes.pop()
    require(cell_width > 0 and cell_height > 0 and width % cell_width == height % cell_height == 0,
            "Atlas does not form a complete bitmap font grid")
    columns, rows = width // cell_width, height // cell_height
    codepoints = [["\0"] * columns for _ in range(rows)]
    glyphs = {}
    for name, rect in sorted(atlas["glyphs"].items()):
        x, x_remainder = divmod(rect["x"], cell_width)
        y, y_remainder = divmod(rect["y"], cell_height)
        require(x_remainder == y_remainder == 0 and 0 <= x < columns and 0 <= y < rows,
                f"Glyph {name} does not fit the bitmap font grid")
        require(codepoints[y][x] == "\0", f"Duplicate glyph cell: {name}")
        # Use physical cell indices so edits to manifest order do not renumber existing glyphs.
        glyph = chr(0xE100 + y * columns + x)
        codepoints[y][x] = glyphs[name] = glyph
    require(all(name in glyphs for entry in atlas["entities"].values() for name in entry.values()),
            "Entity glyph map references an unknown glyph")
    path = "font/entity_glyphs.png"
    add(files, f"{ASSET_ROOT}/textures/{path}", content)
    add(files, f"{ASSET_ROOT}/font/entity_glyphs.json", json_bytes({"providers": [{
        "type": "bitmap", "file": f"{NS}:{path}", "ascent": 8, "height": 9,
        "chars": ["".join(row) for row in codepoints],
    }]}))
    return glyphs, atlas["entities"]


def read_entity_bindings(repo, models):
    classification = repo / "docs/design/art-resource-classification/entities.md"
    bindings = {}
    for line in classification.read_text(encoding="utf-8").splitlines():
        if not line.startswith("| "):
            continue
        links = re.findall(r"\]\(([^)]+\.bbmodel)\)", line)
        if not links:
            continue
        key = re.match(r"^\| \x60([A-Z0-9_-]+)\x60 \|", line)
        if key is None and line.startswith("| 빈사 전환·이동·도움 요청 |"):
            key = "PLAYER_DOWNED_BEACON"
        elif key is not None:
            key = key[1]
        paths = tuple((classification.parent / link).resolve() for link in links)
        require(all(path.is_file() for path in paths), f"Broken asset link in {line.split(' | ')[0]}")
        if key:
            values = [path.stem for path in paths if path.stem not in SOURCE_ONLY]
            require(values and all(value in models for value in values), f"Unexported bound model for {key}")
            require(key not in bindings, f"Repeated entity binding {key}")
            bindings[key] = list(dict.fromkeys(values))

    require(HOWLER in models, "Missing Animated Java Silence Howler")
    bindings["EN-D17-01"] = [HOWLER]
    required = {name for name in models if not name.startswith("story-")}
    require(required == {model for bound in bindings.values() for model in bound},
            "Every non-Story rig needs an entity ID binding")
    # Story variants are resolved by model slug by the runtime, since these scene rows have no entity ID.
    return dict(sorted(bindings.items()))


def validate_archive(files, manifest):
    for model in manifest["models"].values():
        count = len(model["parts"])
        for part in model["parts"]:
            namespace, path = part["item"].split(":", maxsplit=1)
            definition = json.loads(files[f"assets/{namespace}/items/{path}.json"])
            namespace, path = definition["model"]["model"].split(":", maxsplit=1)
            mesh = json.loads(files[f"assets/{namespace}/models/{path}.json"])
            for name in mesh["textures"].values():
                if not name.startswith("#"):
                    namespace, path = name.split(":", maxsplit=1)
                    require(path.startswith("item/"), f"Texture is outside the item atlas: {name}")
                    require(f"assets/{namespace}/textures/{path}.png" in files, f"Missing texture: {name}")
        for clip in model["clips"].values():
            require(len(clip["frames"]) == clip["ticks"] + 1, "Animation does not include both endpoints")
            require(all(len(frame) == count for frame in clip["frames"]), "Animation frame part count mismatch")
    require(f"{ASSET_ROOT}/items/vfx/guard_cut_01.json" in files, "Existing VFX entries were omitted")


def add_world_models(repo, files, models, bindings):
    world_root = repo / "assets/world/season1/models"
    matchers = {
        "facilities": re.compile(r"(fac-r[0-9]{2})-.+"),
        "nodes": re.compile(r"(node-d[0-9]{2}-.+)"),
        "story": re.compile(r"(pres-st[0-9]+-d[0-9]+)-.+"),
    }
    for directory, pattern in matchers.items():
        sources = sorted((world_root / directory).glob("*.bbmodel"))
        require(sources, f"No World source models in {directory}")
        for source in sources:
            match = pattern.fullmatch(source.stem)
            require(match is not None, f"No World content ID in {source.name}")
            content_id = match[1].upper()
            require(content_id not in bindings and source.stem not in models,
                    f"Ambiguous World model binding: {source.name}")
            bindings[content_id] = [source.stem]
            try:
                models[source.stem] = pack_model(source, files, "world")
            except (KeyError, ValueError, ZeroDivisionError) as error:
                raise ValueError(f"Cannot export {source}: {error}") from error


def build(repo, output_dir):
    wsplugin = repo / "plugins/wsplugin"
    vfx = wsplugin / "resourcepacks/skill-vfx"
    files = {path.relative_to(vfx).as_posix(): path.read_bytes()
             for path in sorted(vfx.rglob("*")) if path.is_file()}
    pack = json.loads(files["pack.mcmeta"])
    pack["pack"]["description"] = "WildSurvival S1 entity and world visuals and skill VFX for Minecraft 26.2"
    files["pack.mcmeta"] = json_bytes(pack)

    entities_root = repo / "assets/entities"
    source_root = entities_root / "season1"
    source_models = [model for model in sorted((source_root / "models").rglob("*.bbmodel"))
                     if model.stem not in SOURCE_ONLY]
    source_models.append(entities_root / "en-d17-01" / f"{HOWLER}.ajblueprint")
    models = {}
    for path in source_models:
        require(path.stem not in models, f"Ambiguous model file stem: {path.stem}")
        try:
            models[path.stem] = pack_model(path, files, "entity")
        except (KeyError, ValueError, ZeroDivisionError) as error:
            raise ValueError(f"Cannot export {path}: {error}") from error

    glyphs, entity_glyphs = glyph_atlas(source_root, files)
    bindings = read_entity_bindings(repo, models)
    add_world_models(repo, files, models, bindings)
    manifest = {
        "models": dict(sorted(models.items())),
        "entities": dict(sorted(bindings.items())),
        "glyphs": glyphs,
        "entityGlyphs": entity_glyphs,
    }
    validate_archive(files, manifest)
    output_dir.mkdir(parents=True, exist_ok=True)
    rigs = output_dir / "entity-rigs.json.gz"
    rigs.write_bytes(gzip.compress(json_bytes(manifest), mtime=0))
    archive = output_dir / "ws-entity-art-26.2.zip"
    with ZipFile(archive, "w") as handle:
        for path, content in sorted(files.items()):
            name = PurePosixPath(path)
            require(not name.is_absolute() and ".." not in name.parts, f"Invalid pack path {name}")
            info = ZipInfo(name.as_posix())
            info.create_system = 3
            info.external_attr = 0o100644 << 16
            handle.writestr(info, content, compress_type=ZIP_DEFLATED, compresslevel=9)
    with ZipFile(archive) as handle:
        require(handle.testzip() is None, "ZIP verification failed")
    clips = sum(len(model["clips"]) for model in models.values())
    parts = sum(len(model["parts"]) for model in models.values())
    print(f"{len(models)} rigs, {parts} independently tracked parts, {clips} clips, {len(glyphs)} glyphs")
    print(f"{archive} ({archive.stat().st_size} bytes), SHA-1 {hashlib.sha1(archive.read_bytes()).hexdigest()}")
    print(f"{rigs} ({rigs.stat().st_size} bytes)")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo", type=Path, default=Path(__file__).resolve().parents[3])
    parser.add_argument("--output-dir", type=Path, required=True)
    args = parser.parse_args()
    build(args.repo.resolve(), args.output_dir.resolve())


if __name__ == "__main__":
    main()
