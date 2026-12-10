import re

from .gear_colors import canvas, facet, mark, style


SUITS = {
    "PIONEER": ("pioneer", "bars", "open"),
    "SCOUT": ("scout", "eye", "light"),
    "VANGUARD": ("bastion", "chevron", "heavy"),
    "OBSERVER": ("toxin", "eye", "visor"),
    "MED": ("medic", "cross", "light"),
    "CTRL": ("phase", "pulse", "visor"),
    "GUARD": ("guard", "split", "heavy"),
    "PURIFIER": ("purify", "diamond", "visor"),
    "INTERRUPT": ("break", "split", "open"),
    "REBUILD": ("cinder", "flame", "heavy"),
}

CHESTPIECES = {
    "EQL-D10-AR": ("signalcloth", "pulse", "light"),
    "EQD20-EP-AR01": ("relay", "split", "visor"),
    "EQD20-LG-AR01": ("graft", "stitch", "heavy"),
    "EQD50-B30-AR01": ("mutant", "spore", "visor"),
    "EQD50-B40-AR01": ("watch", "hook", "open"),
}

PIONEER_SLOTS = {"C01": "head", "C02": "chest", "C03": "legs", "C04": "feet"}


def armor_spec(item):
    item_id = item["id"]
    if item_id in CHESTPIECES:
        palette, motif, profile = CHESTPIECES[item_id]
        return style(palette, motif), "chest", profile
    if item_id.startswith("EQL-AR-C"):
        palette, motif, profile = SUITS["PIONEER"]
        return style(palette, motif), PIONEER_SLOTS[item_id.rsplit("-", 1)[-1]], profile
    match = re.search(r"-(\w+)-(HEAD|CHEST|LEGS|FEET)$", item_id)
    if not match:
        raise ValueError(f"Missing armor layer specification for {item_id}")
    set_name, slot = match.groups()
    palette, motif, profile = SUITS[set_name]
    return style(palette, motif), slot.lower(), profile


def _helm(draw, p, motif, profile):
    base = {
        "open": [(5, 12), (7, 7), (13, 5), (19, 5), (24, 7), (27, 12), (27, 21), (24, 25), (20, 25), (20, 20), (12, 20), (12, 25), (7, 25), (5, 21)],
        "light": [(6, 10), (9, 6), (16, 4), (23, 6), (26, 10), (27, 19), (22, 23), (10, 23), (5, 19)],
        "visor": [(7, 8), (11, 5), (21, 5), (25, 8), (27, 14), (27, 20), (23, 25), (9, 25), (5, 20), (5, 14)],
        "heavy": [(5, 10), (8, 8), (8, 5), (12, 5), (16, 3), (20, 5), (23, 5), (23, 8), (27, 10), (27, 22), (23, 26), (8, 26), (5, 22)],
    }[profile]
    facet(draw, base, [(6, 17), (7, 11), (10, 8), (15, 6), (21, 6)], p)
    draw.polygon([(7, 13), (11, 11), (21, 11), (25, 13), (24, 20), (20, 22), (12, 22), (8, 20)],
                 fill=p.shadow, outline=p.outline)
    if profile == "open":
        draw.rectangle((12, 17, 20, 24), fill=(0, 0, 0, 0))
        draw.line((11, 17, 11, 24), fill=p.light)
        draw.line((21, 17, 21, 24), fill=p.outline)
    else:
        draw.line((9, 15, 23, 15), fill=p.outline, width=2)
        draw.line((10, 15, 22, 15), fill=p.accent)
        draw.line((12, 15, 17, 15), fill=p.glint)
        draw.line((13, 20, 19, 20), fill=p.base)
    mark(draw, (16, 9), motif, p)
    draw.point((8, 19), fill=p.glint)


def _breastplate(draw, p, motif, profile):
    wing = {"open": 4, "light": 5, "visor": 4, "heavy": 2}[profile]
    left_y = 8 if profile == "heavy" else 10
    body = [(wing, left_y), (10, 6), (13, 8), (18, 8), (21, 6), (31 - wing, left_y), (31 - wing, 17),
            (22, 16), (23, 26), (20, 28), (11, 28), (8, 26), (9, 16), (wing, 17)]
    if profile == "visor":
        body[0] = (wing, 7)
        body[5] = (31 - wing, 7)
    facet(draw, body, [(wing + 1, 15), (wing + 1, left_y + 2), (10, 7), (13, 9), (18, 9)], p)
    draw.polygon([(10, 14), (15, 11), (22, 14), (21, 24), (16, 26), (10, 23)], fill=p.shadow, outline=p.outline)
    draw.polygon([(11, 14), (15, 12), (21, 14), (21, 20), (16, 23), (11, 21)], fill=p.base)
    draw.line([(11, 16), (13, 14), (18, 14)], fill=p.light)
    mark(draw, (16, 17), motif, p)
    draw.line([(4, 13), (8, 11), (9, 12)], fill=p.accent)
    draw.line([(22, 11), (26, 12), (27, 14)], fill=p.shadow)
    draw.line((11, 25, 20, 25), fill=p.light if profile == "light" else p.outline)
    draw.point((16, 25), fill=p.glint)


def _greaves(draw, p, motif, profile):
    width = 6 if profile == "light" else 5
    body = [(width, 8), (9, 5), (22, 5), (31 - width, 8), (31 - width, 26), (21, 28), (17, 26),
            (17, 16), (14, 16), (14, 26), (10, 28), (width, 26)]
    facet(draw, body, [(width + 1, 25), (width + 1, 9), (10, 6), (21, 6)], p)
    draw.rectangle((8, 11, 23, 13), fill=p.shadow)
    draw.line((9, 11, 22, 11), fill=p.accent)
    draw.polygon([(9, 17), (12, 17), (13, 20), (12, 25), (8, 24), (8, 19)], fill=p.shadow)
    draw.polygon([(19, 19), (21, 17), (24, 19), (24, 24), (20, 25)], fill=p.shadow)
    draw.line([(8, 22), (8, 19), (10, 18), (12, 18)], fill=p.light)
    draw.line([(19, 22), (19, 20), (21, 18), (23, 19)], fill=p.light)
    mark(draw, (16, 11), motif, p)
    for x in (10, 22):
        draw.point((x, 21), fill=p.glint)
        draw.line((x - 1, 24, x + 1, 24), fill=p.accent)
    if profile == "heavy":
        draw.line((7, 26, 12, 26), fill=p.outline)
        draw.line((19, 26, 24, 26), fill=p.outline)


def _boots(draw, p, motif, profile):
    elevated = 6 if profile in {"light", "visor"} else 8
    body = [(8, elevated + 3), (12, elevated + 1), (16, elevated + 3), (16, 21), (13, 25), (4, 25),
            (2, 23), (2, 20), (7, 17)]
    facet(draw, body, [(3, 21), (7, 18), (9, 12), (12, elevated + 2), (14, elevated + 3)], p)
    body = [(18, elevated), (24, elevated), (27, elevated + 3), (27, 18), (30, 21), (30, 25), (28, 27),
            (19, 27), (15, 24), (15, 19), (17, 17)]
    facet(draw, body, [(16, 23), (17, 19), (19, 16), (19, elevated + 2), (23, elevated + 2)], p)
    draw.polygon([(3, 22), (6, 20), (13, 19), (14, 22), (12, 24), (4, 24)], fill=p.shadow)
    draw.polygon([(17, 21), (22, 19), (26, 20), (29, 23), (27, 25), (19, 25)], fill=p.shadow)
    draw.line((4, 23, 8, 23), fill=p.light)
    draw.line((20, 24, 26, 24), fill=p.light)
    mark(draw, (22, 13), motif, p)
    draw.line((9, 13, 14, 13), fill=p.accent)
    draw.point((11, 13), fill=p.glint)


def render(item):
    (p, motif), slot, profile = armor_spec(item)
    image, draw = canvas()
    match slot:
        case "head":
            _helm(draw, p, motif, profile)
        case "chest":
            _breastplate(draw, p, motif, profile)
        case "legs":
            _greaves(draw, p, motif, profile)
        case "feet":
            _boots(draw, p, motif, profile)
    return image


def _cuboid_faces(u, v, w, h, d):
    return {
        "top": (u + d, v, w, d),
        "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h),
        "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h),
        "back": (u + 2 * d + w, v + d, w, h),
    }


def _plated_uv(draw, faces, p, visible=None):
    for face, (x, y, width, height) in faces.items():
        if visible is not None and face not in visible:
            continue
        start, end = (0, height) if visible is None else visible[face]
        y0, y1 = y + start, y + end - 1
        if y0 > y1:
            continue
        draw.rectangle((x, y0, x + width - 1, y1), fill=p.shadow)
        if width >= 3 and y1 >= y0 + 1:
            fill = p.base if face in {"top", "front", "right"} else p.shadow
            draw.rectangle((x + 1, y0, x + width - 2, y1 - 1), fill=fill)
            draw.line((x + 1, y0, x + width - 2, y0), fill=p.light)
            if y1 >= y0 + 4:
                draw.line((x + 1, y0 + 2, x + 1, y1 - 2), fill=p.base)


def _armor_head(draw, p, motif, profile):
    faces = _cuboid_faces(0, 0, 8, 8, 8)
    _plated_uv(draw, faces, p)
    if profile in {"open", "light"}:
        draw.rectangle((10, 13, 13, 15), fill=(0, 0, 0, 0))
        draw.rectangle((17, 2, 22, 7), fill=(0, 0, 0, 0))
    else:
        draw.line((9, 13, 14, 13), fill=p.outline)
        draw.line((10, 13, 13, 13), fill=p.glint)
    # Keep the crest entirely on the crown mesh rather than crossing UV islands.
    mark(draw, (12, 3), motif, p)
    draw.point((9, 12), fill=p.accent)
    draw.point((14, 12), fill=p.accent)


def _armor_chest(draw, p, motif, profile):
    body = _cuboid_faces(16, 16, 8, 12, 4)
    arms = _cuboid_faces(40, 16, 4, 12, 4)
    _plated_uv(draw, body, p)
    arm_depth = 7 if profile == "light" else 9
    visible = {face: (0, arm_depth) for face in ("front", "right", "left", "back")}
    visible["top"] = (0, 4)
    _plated_uv(draw, arms, p, visible)
    draw.line((21, 30, 26, 30), fill=p.accent)
    mark(draw, (23, 24), motif, p)
    draw.line((33, 23, 38, 23), fill=p.base)
    draw.point((35, 22), fill=p.accent)
    for x in (40, 44, 48, 52):
        draw.line((x + 1, 20 + arm_depth - 2, x + 2, 20 + arm_depth - 2), fill=p.accent)


def _armor_legs(draw, p, motif):
    waist = _cuboid_faces(16, 16, 8, 12, 4)
    waist_visible = {face: (8, 12) for face in ("front", "right", "left", "back")}
    waist_visible["bottom"] = (0, 4)
    _plated_uv(draw, waist, p, waist_visible)
    draw.line((21, 29, 26, 29), fill=p.accent)
    draw.point((23, 29), fill=p.glint)
    legs = _cuboid_faces(0, 16, 4, 12, 4)
    _plated_uv(draw, legs, p)
    draw.line((5, 24, 6, 25), fill=p.accent)
    draw.line((5, 27, 6, 27), fill=p.glint)
    if motif in {"cross", "stitch", "split", "pulse"}:
        draw.point((6, 24), fill=p.glint)


def _armor_feet(draw, p, motif, profile):
    legs = _cuboid_faces(0, 16, 4, 12, 4)
    start = 4 if profile == "heavy" else 5 if profile == "visor" else 6
    visible = {face: (start, 12) for face in ("front", "right", "left", "back")}
    visible["bottom"] = (0, 4)
    _plated_uv(draw, legs, p, visible)
    for x in (0, 4, 8, 12):
        draw.line((x + 1, 21 + start, x + 2, 21 + start), fill=p.accent)
    draw.point((5, 22 + start), fill=p.glint)
    if motif in {"chevron", "flame", "bars", "split"}:
        draw.point((6, 23 + start), fill=p.light)


def render_worn(item):
    (p, motif), slot, profile = armor_spec(item)
    image, draw = canvas((64, 32))
    match slot:
        case "head":
            _armor_head(draw, p, motif, profile)
        case "chest":
            _armor_chest(draw, p, motif, profile)
        case "legs":
            _armor_legs(draw, p, motif)
        case "feet":
            _armor_feet(draw, p, motif, profile)
    return image
