"""Validate the Season 1 item asset catalog, atlas frames, and editable models."""

from base64 import b64decode
from collections import Counter
from io import BytesIO
from math import isfinite
from pathlib import Path
import json
import re

from PIL import Image, ImageChops


ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "assets/items/season1"
CATALOG = ROOT / "기획/09 데이터와 밸런스/ART-ITEMS 아이템·장비.md"
WORK_LABELS = {"atlas": "2D atlas", "blockbench": "Blockbench", "both": "2D atlas + Blockbench"}
SHEETS = {"inventory.png", "armor-worn.png", "shield-held.png", "weapon-states.png"}
PLACED_PORTABLES = {"WSI-PORTABLE-PURIFIER", "WSI-PORTABLE-SIGNAL_STAKE"}
PULLING = {f"pulling_{stage}": "weapon-states.png" for stage in range(3)}


def require(condition, message):
    if not condition:
        raise ValueError(message)


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8-sig"))


def expected_work(item_id, name):
    if item_id.startswith("WSI-FAC-") or item_id in PLACED_PORTABLES:
        return "both"
    if name.endswith("(단검)") or item_id.startswith("EQL-UT-RC-"):
        return "blockbench"
    return "atlas"


def check_classification():
    catalog = CATALOG.read_text(encoding="utf-8-sig")
    scope = catalog.split("## 재료·진행 증명", 1)[1].split("## 바닐라 원자재 등록", 1)[0]
    source = [(item_id, name.replace("`", "")) for item_id, name in
              re.findall(r"^\| `([^`]+)` \| ([^|]+?) \|", scope, re.M)]
    require(len(source) == len({item_id for item_id, _ in source}) == 300,
            "The confirmed catalog must contain 300 unique IDs.")

    rows = read_json(ASSETS / "classification.json")
    require([(row["id"], row["name"]) for row in rows] == source,
            "classification.json IDs, item names, or order differ from the catalog.")
    for row in rows:
        item_id, name = row["id"], row["name"]
        work = expected_work(item_id, name)
        require(row["work"] == work, f"{item_id}: expected work {work}.")
        require(("existingModel" in row) == (work == "blockbench"),
                f"{item_id}: existing model assignment differs from the classification.")

    markdown = (ASSETS / "classification.md").read_text(encoding="utf-8-sig")
    table = re.findall(r"^\| `([^`]+)` \| ([^|]+?) \| ([^|]+?) \|", markdown, re.M)
    require(table == [(row["id"], row["name"], WORK_LABELS[row["work"]]) for row in rows],
            "classification.md does not match the JSON classification.")
    work_counts = Counter(row["work"] for row in rows)
    for work, count in work_counts.items():
        require(f"| {WORK_LABELS[work]} | {count} |" in markdown,
                f"classification.md has an incorrect total for {WORK_LABELS[work]}.")
    return rows


def expected_textures(name):
    if name.endswith("(다리)"):
        return {"humanoid_leggings": "armor-worn.png"}
    if name.endswith(("(머리)", "(몸통)", "(발)")):
        return {"humanoid": "armor-worn.png"}
    if name.endswith("(방패)"):
        return {"shield": "shield-held.png"}
    if name.endswith("(활)"):
        return PULLING
    if name.endswith("(석궁)"):
        return {**PULLING, "arrow": "weapon-states.png", "firework": "weapon-states.png"}
    return {}


def load_sheets(definitions):
    require(set(definitions) == SHEETS == {path.name for path in ASSETS.glob("*.png")},
            "Declared atlas sheets and PNG files do not match the delivery.")
    sheets = {}
    for filename, definition in definitions.items():
        with Image.open(ASSETS / filename) as opened:
            require(opened.mode == "RGBA" and opened.format == "PNG", f"{filename}: expected an RGBA PNG.")
            image = opened.copy()
        tile = definition["tile"]
        require(len(tile) == 2 and all(type(n) is int and n > 0 for n in tile), f"{filename}: bad tile size.")
        require(list(image.size) == definition["size"], f"{filename}: declared and actual image sizes differ.")
        sheets[filename] = (image, tile, Image.new("L", image.size))
    return sheets


def check_frame(frame, expected_sheet, sheets, label):
    require(frame.get("sheet") == expected_sheet, f"{label}: expected atlas {expected_sheet}.")
    image, tile, mask = sheets[expected_sheet]
    rect = frame["rect"]
    require(len(rect) == 4 and all(type(n) is int for n in rect), f"{label}: invalid atlas rectangle.")
    x, y, width, height = rect
    require([width, height] == tile and 0 <= x <= image.width - width and 0 <= y <= image.height - height,
            f"{label}: atlas rectangle {rect} is outside the declared tile size or image bounds.")
    box = (x, y, x + width, y + height)
    require(mask.crop(box).getbbox() is None, f"{label}: atlas rectangle overlaps an existing frame.")
    mask.paste(255, box)
    frame_image = image.crop(box)
    visible = frame_image.getchannel("A").getbbox()
    require(visible is not None, f"{label}: atlas frame has no visible pixels.")
    cropped = frame_image.crop(visible)
    cropped = Image.alpha_composite(Image.new("RGBA", cropped.size), cropped)
    return cropped.size, cropped.tobytes()


def vector(value, size):
    return (isinstance(value, list) and len(value) == size
            and all(type(number) in {int, float} and isfinite(number) for number in value))


def element_ids(outliner):
    for node in outliner:
        if isinstance(node, str):
            yield node
        else:
            yield from element_ids(node["children"])


def check_model(path):
    label = str(path.relative_to(ROOT))
    model = read_json(path)
    require(model["meta"]["model_format"] == "java_block", f"{label}: not a Java Blockbench project.")
    require(model["elements"] and model["textures"], f"{label}: editable elements and textures are required.")
    texture_sizes = []
    for texture in model["textures"]:
        prefix, _, encoded = texture.get("source", "").partition(",")
        require(prefix == "data:image/png;base64", f"{label}: model texture must be an embedded PNG.")
        with Image.open(BytesIO(b64decode(encoded, validate=True))) as image:
            require(image.format == "PNG" and image.convert("RGBA").getchannel("A").getbbox(),
                    f"{label}: model texture is not a visible PNG.")
            require((texture["width"], texture["height"]) == image.size,
                    f"{label}: declared and actual texture dimensions differ.")
        size = [texture["uv_width"], texture["uv_height"]]
        require(vector(size, 2) and all(n > 0 for n in size), f"{label}: invalid texture UV dimensions.")
        texture_sizes.append(size)

    ids = []
    for element in model["elements"]:
        ids.append(element["uuid"])
        lower, upper = element["from"], element["to"]
        require(element["type"] == "cube" and vector(lower, 3) and vector(upper, 3)
                and all(low < high for low, high in zip(lower, upper)),
                f"{label}: {element['name']} is not an editable cube with positive dimensions.")
        bound_faces = 0
        for direction, face in element["faces"].items():
            texture = face.get("texture")
            if texture is None or texture == -1:
                continue
            require(type(texture) is int and 0 <= texture < len(texture_sizes),
                    f"{label}: {element['name']} {direction} face refers to a missing texture.")
            width, height = texture_sizes[texture]
            uv = face["uv"]
            require(vector(uv, 4) and uv[0] != uv[2] and uv[1] != uv[3]
                    and all(0 <= n <= max_uv for n, max_uv in zip(uv, (width, height, width, height))),
                    f"{label}: {element['name']} {direction} face has an invalid UV rectangle.")
            bound_faces += 1
        require(bound_faces, f"{label}: {element['name']} has no texture binding.")
    require(len(set(ids)) == len(ids) and Counter(element_ids(model["outliner"])) == Counter(ids),
            f"{label}: outliner does not reference every editable element exactly once.")


def model_path(row, reference):
    item_id = row["id"]
    relative_path = Path(reference)
    require(not relative_path.is_absolute() and relative_path.suffix == ".bbmodel",
            f"{item_id}: expected a relative Blockbench project path.")
    path = (ASSETS / relative_path).resolve()
    if row["work"] == "blockbench":
        require(path == (ROOT / row["existingModel"]).resolve() and path.is_relative_to(ROOT / "assets/items"),
                f"{item_id}: wrong existing Blockbench project path.")
    else:
        require(path.is_relative_to(ASSETS / "models"), f"{item_id}: generated model is outside the model directory.")
    return path


def verify():
    rows = check_classification()
    index = read_json(ASSETS / "asset-index.json")
    require(index["version"] == 1, "Unexpected asset index version.")
    require(set(index["items"]) == {row["id"] for row in rows}, "Asset index ID coverage differs from the catalog.")
    sheets = load_sheets(index["sheets"])
    icon_signatures = {}
    models = set()
    counts = Counter()
    for row in rows:
        item_id, work = row["id"], row["work"]
        entry = index["items"][item_id]
        require(("icon" in entry) == (work in {"atlas", "both"}), f"{item_id}: unexpected icon assignment.")
        require(("model" in entry) == (work in {"blockbench", "both"}), f"{item_id}: unexpected model assignment.")
        textures = expected_textures(row["name"])
        require(set(entry.get("textures", {})) == set(textures), f"{item_id}: incorrect auxiliary texture keys.")
        if "icon" in entry:
            signature = check_frame(entry["icon"], "inventory.png", sheets, item_id)
            require(signature not in icon_signatures,
                    f"{item_id}: duplicate visible icon for {icon_signatures.get(signature)}.")
            icon_signatures[signature] = item_id
        for key, filename in textures.items():
            check_frame(entry["textures"][key], filename, sheets, f"{item_id}/{key}")
            counts[key] += 1
        if "model" in entry:
            path = model_path(row, entry["model"])
            require(path not in models and path.is_file(), f"{item_id}: duplicate or missing model {path.name}.")
            check_model(path)
            models.add(path)

    model_directory = ASSETS / "models"
    require({path.resolve() for path in model_directory.rglob("*.bbmodel")} ==
            {path for path in models if path.is_relative_to(model_directory)}, "Generated model file coverage differs.")
    for filename, (image, _, mask) in sheets.items():
        unused = ImageChops.multiply(image.getchannel("A"), ImageChops.invert(mask))
        require(unused.getbbox() is None, f"{filename}: visible pixels outside indexed atlas frames.")
    print(f"Verified {len(rows)} item IDs, {len(icon_signatures)} unique icons, "
          f"{sum(counts.values())} auxiliary texture frames, and {len(models)} editable models.")


if __name__ == "__main__":
    try:
        verify()
    except (ValueError, KeyError, OSError) as error:
        raise SystemExit(f"Item asset verification failed: {error}") from error
