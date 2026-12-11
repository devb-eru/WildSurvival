"""Build the WildSurvival GUI, entity, and skill VFX pack for Minecraft 26.2 (Pillow required)."""

import argparse
from hashlib import sha1
import io
import json
from pathlib import Path
import re
from zipfile import ZIP_DEFLATED, ZipFile, ZipInfo

from PIL import Image, ImageDraw, ImageFilter, ImageOps


NAMESPACE = "assets/wildsurvival"
BASE_RELEASE = "plugins/wsplugin/resourcepacks/releases/ws-entity-art-26.2.zip"
PACK_PATH = re.compile(r"[a-z0-9_.-]+(?:/[a-z0-9_.-]+)*")
SCREEN_WIDTH, SCREEN_HEIGHT = 176, 222
TOP_Y, PLAYER_Y, HOTBAR_Y = 18, 139, 197
SLOT_X, PITCH, ITEM_SIZE = 8, 18, 16
FONTS = {"menu": "\ue000", "codex": "\ue001", "craft": "\ue002"}
INVENTORY_LAYOUTS = "assets/ui/season1/inventory-layouts.json"

INK = "#1b170f"
WALNUT = "#352820"
WALNUT_MID = "#4b372a"
WALNUT_EDGE = "#795840"
PAPER = "#e4d4af"
PAPER_LIGHT = "#f5e6c4"
PAPER_SHADE = "#aa8c65"
PEWTER = "#777971"
METAL_LIGHT = "#aca99a"
AMBER = "#e3a649"
WELL = "#29221b"
WELL_EDGE = "#534236"
WELL_SHADE = "#1c1815"

# Functional surfaces share the same frame and reserve amber for decisive actions.
COMPARTMENTS = {
    "walnut": (WALNUT_MID, WALNUT_EDGE, WELL, WELL_EDGE),
    "paper": (PAPER, PAPER_SHADE, "#403025", PAPER_SHADE),
    "metal": ("#3a3931", PEWTER, "#2d2b24", "#605f52"),
    "tray": ("#31251c", "#6a4d35", WELL, "#624a36"),
    "action": (WALNUT_MID, WALNUT_EDGE, WELL, AMBER),
    "guarded": ("#422c23", "#865f4a", WELL, "#865f4a"),
    "silver": ("#383731", "#807f75", WELL, "#807f75"),
    "gold": ("#4c3827", "#a88758", WELL, "#a88758"),
    "prism": ("#3b303a", "#897486", WELL, "#897486"),
    "party": ("#394034", "#78836a", WELL, "#78836a"),
}

MENU_PRIMARY = (19, 21, 23, 25)
MENU_SECONDARY = (27, 29, 31, 33, 35, 37, 39, 41, 43, 45)
CODEX_ENTRIES = tuple(row * 9 + column for row in range(1, 5) for column in range(1, 8))
CRAFT_INPUTS = (11, 12, 13, 20, 21, 22, 29, 30, 31)

# Tight icon-only rectangles in the accepted 1254×1254 player-menu mockup.
MOCKUP_ICONS = {
    "menu_craft": (263, 215, 405, 331),
    "menu_codex": (465, 220, 600, 325),
    "menu_stats": (657, 216, 804, 333),
    "menu_equipment": (863, 219, 986, 325),
    "menu_skills": (271, 409, 372, 492),
    "menu_augments": (420, 409, 531, 492),
    "menu_ledger": (572, 411, 682, 493),
    "menu_settings": (728, 413, 839, 493),
    "menu_guide": (886, 408, 985, 490),
    "menu_party": (879, 556, 1002, 645),
}

# Compact Korean labels for the four primary destinations.
PRIMARY_PIXELS = {
    "제": ("11100101", "01000101", "01001101", "10100101", "00000101", "00000101", "00000101"),
    "작": ("11110010", "01100010", "10010011", "00000010", "01111100", "00000100", "00000100"),
    "도": ("11111100", "10000000", "11111100", "00100000", "00100000", "11111110", "00000000"),
    "감": ("11110010", "00010011", "00010010", "00000000", "01111100", "01000100", "01111100"),
    "스": ("00100000", "00100000", "01010000", "10001000", "00000000", "11111110", "00000000"),
    "탯": ("11100101", "10001101", "11100101", "10000101", "11100101", "00010000", "00101000"),
    "장": ("11110010", "01100010", "10010011", "00000010", "00111000", "01000100", "00111000"),
    "비": ("10010010", "10010010", "11110010", "10010010", "10010010", "11110010", "00000010"),
}


def slot_origin(slot):
    return SLOT_X + slot % 9 * PITCH, TOP_Y + slot // 9 * PITCH


def slot_well(draw, x, y, *, fill=WELL, edge=WELL_EDGE):
    draw.rectangle((x - 1, y - 1, x + ITEM_SIZE, y + ITEM_SIZE), fill=edge)
    draw.line((x - 1, y - 1, x + ITEM_SIZE, y - 1), fill=WELL_SHADE)
    draw.line((x - 1, y, x - 1, y + ITEM_SIZE), fill=WELL_SHADE)
    draw.rectangle((x, y, x + ITEM_SIZE - 1, y + ITEM_SIZE - 1), fill=fill)
    if edge == AMBER:
        draw.line((x, y - 1, x + ITEM_SIZE, y - 1), fill=AMBER)


def frame(draw, height=SCREEN_HEIGHT):
    draw.rectangle((0, 0, 175, height - 1), fill=INK)
    draw.rectangle((1, 1, 174, height - 2), fill=WALNUT_MID, outline=WALNUT_EDGE)
    draw.rectangle((4, 3, 171, height - 4), fill=WALNUT, outline=INK)
    # Discrete grain on the rails keeps the dark framing readable at small GUI scales.
    for x in range(8, 168, 17):
        draw.line((x, 2, x + 8, 2), fill="#664935")
        draw.line((x + 3, height - 3, x + 10, height - 3), fill="#664935")
    for y in range(9, height - 14, 17):
        draw.line((2, y, 2, y + 7), fill="#664935")
        draw.line((173, y + 3, 173, y + 11), fill="#664935")
    for x, y in ((1, 1), (168, 1), (1, height - 8), (168, height - 8)):
        draw.rectangle((x, y, x + 6, y + 6), fill=PEWTER, outline=INK)
        draw.line((x + 1, y + 1, x + 5, y + 1), fill=METAL_LIGHT)
        draw.rectangle((x + 3, y + 3, x + 4, y + 4), fill=WALNUT)


def parchment(draw, bounds):
    x, y, right, bottom = bounds
    draw.polygon(((x + 2, y), (right - 3, y), (right, y + 3), (right, bottom - 2),
                  (right - 2, bottom), (x, bottom), (x, y + 2)), fill=PAPER)
    draw.line((x + 2, y, right - 3, y), fill=PAPER_LIGHT)
    draw.line((x + 1, bottom, right - 2, bottom), fill=PAPER_SHADE)
    draw.polygon(((right - 3, y), (right - 3, y + 3), (right, y + 3)), fill=PAPER_SHADE)


def center_label(draw, word, center, top):
    left = center - (9 * len(word) - 1) // 2
    for letter in word:
        for row, values in enumerate(PRIMARY_PIXELS[letter]):
            for column, value in enumerate(values):
                if value == "1":
                    draw.point((left + column, top + row), fill=PAPER)
        left += 9


def layout_slots(value):
    slots = []
    for selection in value.split(","):
        first, separator, last = selection.partition("-")
        start, end = int(first), int(last) if separator else int(first)
        if start > end:
            raise ValueError(f"Reversed slot range {selection!r}")
        slots.extend(range(start, end + 1))
    return slots


def expanded_layouts(repo):
    seen_glyphs = set(FONTS.values()) | {"\ue010", "\ue011", "\ue100", "\ue101"}
    seen_ids, seen_keys = set(), set(FONTS)
    for layout in read_json(repo / INVENTORY_LAYOUTS):
        screen_id, key, rows = (layout[field] for field in ("id", "key", "rows"))
        glyph = chr(int(layout["codepoint"], 16))
        if (screen_id in seen_ids or key in seen_keys or glyph in seen_glyphs
                or re.fullmatch(r"[a-z0-9_]+", key) is None
                or not 0xE020 <= ord(glyph) <= 0xE0FF or not 1 <= rows <= 6):
            raise ValueError(f"Invalid or duplicate inventory layout {screen_id}")
        seen_ids.add(screen_id)
        seen_keys.add(key)
        seen_glyphs.add(glyph)
        groups = []
        used = set()
        for section in layout["groups"]:
            material = section["material"]
            slots = layout_slots(section["slots"])
            if (material not in COMPARTMENTS or len(slots) != len(set(slots))
                    or used.intersection(slots) or min(slots) < 0 or max(slots) >= rows * 9):
                raise ValueError(f"Invalid slots for {screen_id}.{section['role']}: {slots}")
            groups.append((material, slots))
            used.update(slots)
        yield key, glyph, rows, groups


def compartment(draw, material, positions):
    surface, rim, _, _ = COMPARTMENTS[material]
    left = min(x for x, _ in positions) - 2
    right = max(x for x, _ in positions) + ITEM_SIZE + 1
    top = min(y for _, y in positions) - 2
    bottom = max(y for _, y in positions) + ITEM_SIZE + 1
    if material == "paper":
        parchment(draw, (left, top, right, bottom))
    else:
        draw.rectangle((left, top, right, bottom), fill=surface)
        draw.line((left + 1, top, right - 1, top), fill=rim)
        draw.line((left, top + 1, left, bottom - 1), fill=rim)
        draw.line((left + 1, bottom, right, bottom), fill=INK)
        if material == "metal":
            draw.point((left + 2, top + 1), fill=METAL_LIGHT)
            draw.point((right - 2, top + 1), fill=METAL_LIGHT)


def expanded_skin(rows, groups, *, cutouts):
    height = 114 + 18 * rows
    image = Image.new("RGBA", (SCREEN_WIDTH, height))
    draw = ImageDraw.Draw(image)
    frame(draw, height)
    parchment(draw, (6, 3, 167, 15))

    positioned = [(material, [slot_origin(slot) for slot in slots]) for material, slots in groups]
    for material, positions in positioned:
        if len(positions) > 1:
            compartment(draw, material, positions)
    for material, positions in positioned:
        _, _, fill, edge = COMPARTMENTS[material]
        for x, y in positions:
            slot_well(draw, x, y, fill=fill, edge=edge)

    player_y = 31 + 18 * rows
    hotbar_y = player_y + 58
    draw.rectangle((5, player_y - 14, 170, player_y - 3), fill=WALNUT_MID)
    parchment(draw, (6, player_y - 13, 90, player_y - 3))
    draw.line((5, hotbar_y - 3, 170, hotbar_y - 3), fill=WALNUT_EDGE)
    player_positions = [(SLOT_X + column * PITCH, y)
                        for y in (player_y, player_y + PITCH, player_y + 2 * PITCH, hotbar_y)
                        for column in range(9)]
    for x, y in player_positions:
        slot_well(draw, x, y)
    if cutouts:
        top_positions = [position for _, positions in positioned for position in positions]
        for x, y in top_positions + player_positions:
            draw.rectangle((x, y, x + ITEM_SIZE - 1, y + ITEM_SIZE - 1), fill=(0, 0, 0, 0))
    assert image.getbbox() == (0, 0, SCREEN_WIDTH, height)
    return image


def chest_skin(kind, *, cutouts=False):
    image = Image.new("RGBA", (SCREEN_WIDTH, SCREEN_HEIGHT))
    draw = ImageDraw.Draw(image)
    frame(draw)
    parchment(draw, (6, 3, 167, 15))
    draw.rectangle((5, 125, 170, 136), fill=WALNUT_MID)
    parchment(draw, (6, 126, 90, 136))

    if kind == "menu":
        draw.rectangle((7, 37, 168, 69), fill=WALNUT_MID)
        draw.line((7, 37, 168, 37), fill=WELL_EDGE)
        for slot, word in zip(MENU_PRIMARY, ("제작", "도감", "스탯", "장비"), strict=True):
            x, y = slot_origin(slot)
            center_label(draw, word, x + 8, 42)
            slot_well(draw, x, y, edge=AMBER if slot == 19 else WELL_EDGE)
        for slot in (4, *MENU_SECONDARY, 49):
            slot_well(draw, *slot_origin(slot))
    elif kind == "codex":
        parchment(draw, (23, 34, 152, 107))
        for slot in CODEX_ENTRIES:
            slot_well(draw, *slot_origin(slot), fill="#403025", edge=PAPER_SHADE)
        for slot in (4, 45, 49, 53):
            slot_well(draw, *slot_origin(slot))
    elif kind == "craft":
        draw.rectangle((40, 32, 100, 91), fill=WALNUT_MID, outline=WALNUT_EDGE)
        draw.line((42, 90, 98, 90), fill=INK)
        for slot in (4, *CRAFT_INPUTS, 23, 47, 49):
            slot_well(draw, *slot_origin(slot))
        slot_well(draw, *slot_origin(24), edge=AMBER)
        draw.point((124, 71), fill=AMBER)
    else:
        raise ValueError(f"Unknown screen {kind!r}")

    draw.line((5, 194, 170, 194), fill=WALNUT_EDGE)
    for y in (PLAYER_Y, PLAYER_Y + PITCH, PLAYER_Y + 2 * PITCH, HOTBAR_Y):
        for column in range(9):
            slot_well(draw, SLOT_X + column * PITCH, y)

    if cutouts:
        # Exact 16px footprint if a client renderer draws a label above an item.
        occupied = {
            "menu": (4, *MENU_PRIMARY, *MENU_SECONDARY, 49),
            "codex": (4, *CODEX_ENTRIES, 45, 49, 53),
            "craft": (4, *CRAFT_INPUTS, 23, 24, 47, 49),
        }
        locations = [slot_origin(slot) for slot in occupied[kind]]
        locations.extend((SLOT_X + c * PITCH, y)
                         for y in (PLAYER_Y, PLAYER_Y + PITCH, PLAYER_Y + 2 * PITCH, HOTBAR_Y)
                         for c in range(9))
        for x, y in locations:
            draw.rectangle((x, y, x + ITEM_SIZE - 1, y + ITEM_SIZE - 1), fill=(0, 0, 0, 0))

    assert image.getbbox() == (0, 0, SCREEN_WIDTH, SCREEN_HEIGHT)
    return image


def png_bytes(image):
    stream = io.BytesIO()
    image.save(stream, format="PNG", compress_level=9)
    return stream.getvalue()


def json_bytes(data):
    return (json.dumps(data, indent=2, ensure_ascii=True) + "\n").encode("utf-8")


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def add_item(entries, key, sprite):
    if re.fullmatch(r"[a-z0-9_-]+(?:/[a-z0-9_-]+)*", key) is None:
        raise ValueError(f"Invalid glyph resource location {key!r}")
    definition_path = f"{NAMESPACE}/items/gui/{key}.json"
    if definition_path in entries:
        raise ValueError(f"Duplicate GUI item definition {key}")
    if sprite is None:
        entries[definition_path] = json_bytes({"model": {"type": "minecraft:empty"}})
        return
    model_id = f"wildsurvival:item/gui/{key}"
    entries[definition_path] = json_bytes({"model": {"type": "minecraft:model", "model": model_id}})
    entries[f"{NAMESPACE}/models/item/gui/{key}.json"] = json_bytes(
        {"parent": "minecraft:item/generated", "textures": {"layer0": model_id}})
    entries[f"{NAMESPACE}/textures/item/gui/{key}.png"] = png_bytes(sprite)


def atlas_sprites(index_path, index, keys):
    pages = {}
    for key in keys:
        glyph = index["glyphs"][key]
        page_id = glyph["page"]
        if page_id not in pages:
            page_info = index["pages"][page_id]
            with Image.open(index_path.parent / page_info["image"]) as source:
                page = source.copy()
            if page.size != (page_info["width"], page_info["height"]) or page.mode != "RGBA":
                raise ValueError(f"Invalid atlas image {page_info['image']}")
            pages[page_id] = page
        page = pages[page_id]
        x, y, width, height = (glyph[axis] for axis in ("x", "y", "width", "height"))
        if (width, height) != (32, 32) or x % 32 or y % 32 or not (
            0 <= x <= page.width - width and 0 <= y <= page.height - height
        ):
            raise ValueError(f"Invalid 32px atlas cell {key}: {glyph}")
        icon = page.crop((x, y, x + width, y + height))
        minimum, maximum = icon.getchannel("A").getextrema()
        if minimum != 0 or maximum < 250:
            raise ValueError(f"Missing transparency or artwork for {key}")
        yield key, icon


def add_atlas(entries, repo):
    ui_path = repo / "assets/ui/season1/ui-atlas.json"
    ui = read_json(ui_path)
    world_path = (ui_path.parent / ui["externalAtlases"]["world"]["index"]).resolve()
    world = read_json(world_path)
    references = {value for group in ui["coverage"].values() for value in group.values()}
    world_keys = sorted(ref.removeprefix("world:") for ref in references if ref.startswith("world:"))
    local_keys = sorted(ref for ref in references if ":" not in ref)
    if set(local_keys) != ui["glyphs"].keys():
        raise ValueError("UI atlas coverage and glyph entries disagree")
    if len(references) != len(world_keys) + len(local_keys):
        raise ValueError("UI atlas contains an unsupported reference kind")
    for key, sprite in atlas_sprites(ui_path, ui, local_keys):
        add_item(entries, key, sprite)
    for key, sprite in atlas_sprites(world_path, world, world_keys):
        add_item(entries, f"world/{key}", sprite)


def mockup_sprite(image, bounds):
    cropped = image.crop(bounds).convert("RGBA")
    mask = Image.new("L", cropped.size)
    mask.putdata([255 if r >= 54 or g >= 48 or b >= 44 else 0
                  for r, g, b, _ in cropped.get_flattened_data()])
    # The approved sprite crops sit inside dark tile faces. Clear cropped rim
    # fragments that touch the crop perimeter before restoring the sprite outline.
    perimeter = [(x, y) for x in range(mask.width) for y in (0, mask.height - 1)]
    perimeter.extend((x, y) for y in range(mask.height) for x in (0, mask.width - 1))
    for point in perimeter:
        if mask.getpixel(point):
            ImageDraw.floodfill(mask, point, 0)
    mask = mask.filter(ImageFilter.MaxFilter(7))
    cropped.putalpha(mask)
    box = mask.getbbox()
    if box is None:
        raise ValueError(f"No glyph in mockup region {bounds}")
    if min(box[2] - box[0], box[3] - box[1]) < 24:
        raise ValueError(f"Only stray sprite fragments in mockup region {bounds}")
    fitted = ImageOps.contain(cropped.crop(box), (28, 28), Image.Resampling.NEAREST)
    canvas = Image.new("RGBA", (32, 32))
    canvas.paste(fitted, ((32 - fitted.width) // 2, (32 - fitted.height) // 2))
    return canvas


def utility_icons():
    close = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(close)
    draw.rectangle((3, 1, 12, 14), fill=INK)
    draw.rectangle((4, 2, 11, 13), fill=WALNUT_EDGE)
    draw.rectangle((5, 3, 10, 12), fill=WALNUT_MID, outline="#ad8156")
    draw.point((9, 8), fill=AMBER)

    previous = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(previous)
    outline = ((2, 8), (8, 2), (8, 5), (14, 5), (14, 10), (8, 10), (8, 13))
    draw.polygon(outline, fill=PEWTER, outline=INK, width=1)
    draw.line((4, 7, 7, 4), fill=METAL_LIGHT)
    draw.line((8, 6, 13, 6), fill=METAL_LIGHT)
    next_icon = ImageOps.mirror(previous)

    unknown = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(unknown)
    draw.rectangle((3, 2, 12, 13), fill=INK)
    for x, y in ((6, 4), (7, 4), (8, 4), (9, 5), (8, 6), (7, 7), (7, 8), (7, 10)):
        draw.point((x, y), fill=PAPER_SHADE)

    empty = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(empty)
    draw.rectangle((4, 4, 11, 11), outline=WELL_EDGE)
    draw.line((5, 10, 10, 5), fill=PEWTER, width=1)
    return {"close": close, "previous": previous, "next": next_icon,
            "craft_arrow": next_icon, "codex_undiscovered": unknown, "craft_empty": empty,
            "toggle_on": toggle_icon(True), "toggle_off": toggle_icon(False),
            "stat_commit": commit_icon()}


def toggle_icon(enabled):
    icon = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(icon)
    draw.rectangle((1, 4, 14, 11), fill=INK, outline=WALNUT_EDGE)
    draw.rectangle((2, 5, 13, 10), fill="#4d5333" if enabled else "#3b332c")
    x = 8 if enabled else 3
    draw.rectangle((x, 5, x + 4, 10), fill="#90995f" if enabled else PEWTER)
    draw.line((x + 1, 5, x + 4, 5), fill="#bec783" if enabled else METAL_LIGHT)
    draw.line((x, 10, x + 4, 10), fill=WALNUT_EDGE)
    return icon


def commit_icon():
    icon = Image.new("RGBA", (16, 16))
    draw = ImageDraw.Draw(icon)
    points = ((3, 8), (6, 11), (12, 4))
    draw.line(points, fill=INK, width=4)
    draw.line(points, fill=AMBER, width=2)
    return icon


def add_skins(entries, repo, *, cutouts):
    providers = [{"type": "space", "advances": {"\ue010": -8, "\ue011": -169}}]
    for screen, code in FONTS.items():
        resource = f"gui/skins/{screen}.png"
        providers.append({"type": "bitmap", "file": f"wildsurvival:{resource}", "ascent": 13,
                          "height": SCREEN_HEIGHT, "chars": [code]})
        entries[f"{NAMESPACE}/textures/{resource}"] = png_bytes(chest_skin(screen, cutouts=cutouts))
    for screen, code, rows, groups in expanded_layouts(repo):
        image = expanded_skin(rows, groups, cutouts=cutouts)
        resource = f"gui/skins/{screen}.png"
        providers.append({"type": "bitmap", "file": f"wildsurvival:{resource}", "ascent": 13,
                          "height": image.height, "chars": [code]})
        entries[f"{NAMESPACE}/textures/{resource}"] = png_bytes(image)
    for code, glyph in (("\ue100", "story_scene"), ("\ue101", "state_complete")):
        resource = f"item/gui/world/{glyph}.png"
        if f"{NAMESPACE}/textures/{resource}" not in entries:
            raise ValueError(f"Missing shared notice glyph {glyph}")
        providers.append({"type": "bitmap", "file": f"wildsurvival:{resource}", "ascent": 7,
                          "height": 8, "chars": [code]})
    entries[f"{NAMESPACE}/font/gui.json"] = json_bytes({"providers": providers})
    with Image.open(repo / "docs/design/player-gui/mockups/player-menu.png") as image:
        if image.size != (1254, 1254):
            raise ValueError("The original player-menu source dimensions changed")
        for key, bounds in MOCKUP_ICONS.items():
            add_item(entries, key, mockup_sprite(image, bounds))
    for key, icon in utility_icons().items():
        add_item(entries, key, icon.resize((32, 32), Image.Resampling.NEAREST))
    add_item(entries, "blank", None)


def read_pack(path):
    entries = {}
    seen = set()
    with ZipFile(path) as archive:
        for member in archive.infolist():
            name = member.orig_filename
            canonical = name.removesuffix("/")
            if (name != member.filename or PACK_PATH.fullmatch(canonical) is None
                    or any(part in {".", ".."} for part in canonical.split("/"))):
                raise ValueError(f"Invalid resource path in {path}: {name!r}")
            if canonical in seen:
                raise ValueError(f"Duplicate resource path in {path}: {name!r}")
            seen.add(canonical)
            entries[name] = archive.read(member)
    if "pack.mcmeta" not in entries:
        raise ValueError(f"Missing pack.mcmeta in {path}")
    return entries


def pack_version(value):
    return (value, 0) if isinstance(value, int) else tuple(value)


def add_betterhud(entries, pack, target_format):
    generated = read_pack(pack)
    metadata = json.loads(generated["pack.mcmeta"])
    hud_assets = {name: data for name, data in generated.items()
                  if name.startswith("assets/") and not name.endswith("/")}
    for overlay in metadata.get("overlays", {}).get("entries", []):
        if not (pack_version(overlay["min_format"]) <= target_format <= pack_version(overlay["max_format"])):
            continue
        # The declared variant replaces the plugin's generic shaders on the target version.
        prefix = overlay["directory"] + "/"
        hud_assets.update((name.removeprefix(prefix), data) for name, data in generated.items()
                          if name.startswith(prefix + "assets/") and not name.endswith("/"))
    conflicts = sorted(name for name, data in hud_assets.items()
                       if (name in entries and entries[name] != data) or name + "/" in entries)
    if conflicts:
        raise ValueError(f"BetterHud resource paths overlap the combined pack: {', '.join(conflicts)}")
    entries.update(hud_assets)


def build_pack(repo, output, *, cutouts, betterhud_pack=None):
    base_pack = repo / BASE_RELEASE
    if output.resolve() == base_pack.resolve():
        raise ValueError("The merged pack must use a different path from its entity base")
    if betterhud_pack is not None and output.resolve() == betterhud_pack.resolve():
        raise ValueError("The merged pack must use a different path from its BetterHud source")
    entries = read_pack(base_pack)
    metadata = json.loads(entries["pack.mcmeta"])

    gui_entries = {}
    add_atlas(gui_entries, repo)
    add_skins(gui_entries, repo, cutouts=cutouts)
    conflicts = sorted(gui_entries.keys() & {name.removesuffix("/") for name in entries})
    if conflicts:
        raise ValueError(f"GUI resource paths overlap the entity pack: {', '.join(conflicts)}")
    entries.update(gui_entries)

    contents = "GUI, entity visuals, and skill VFX"
    if betterhud_pack is not None:
        target_format = pack_version(metadata["pack"]["min_format"])
        add_betterhud(entries, betterhud_pack, target_format)
        contents = "GUI, BetterHud, entity visuals, and skill VFX"
    metadata["pack"]["description"] = f"WildSurvival S1 {contents} for Minecraft 26.2"
    entries["pack.mcmeta"] = json_bytes(metadata)

    output.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(output, "w") as archive:
        for name, data in sorted(entries.items()):
            entry = ZipInfo(name, date_time=(1980, 1, 1, 0, 0, 0))
            entry.create_system = 3
            entry.external_attr = (0o40755 << 16) | 0x10 if entry.is_dir() else 0o100644 << 16
            archive.writestr(entry, data, compress_type=ZIP_DEFLATED, compresslevel=9)
    digest = sha1(output.read_bytes(), usedforsecurity=False).hexdigest()
    output.with_suffix(output.suffix + ".sha1").write_bytes(f"{digest}\n".encode("ascii"))
    print(f"{output}\nSHA-1 {digest} ({len(entries)} files)")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo", type=Path, default=Path(__file__).resolve().parents[3])
    parser.add_argument("--output", type=Path)
    parser.add_argument("--betterhud-pack", type=Path,
                        help="Merge the generated BetterHud build.zip for the server's GUI and HUD pack")
    parser.add_argument("--cutouts", action="store_true",
                        help="Use transparent item footprints for compatibility checks")
    args = parser.parse_args()
    output = args.output or args.repo / "plugins/wsplugin/build/distributions/ws-season1-gui-26.2.zip"
    build_pack(args.repo, output, cutouts=args.cutouts, betterhud_pack=args.betterhud_pack)


if __name__ == "__main__":
    main()
