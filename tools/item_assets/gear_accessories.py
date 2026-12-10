from .gear_colors import canvas, facet, mark, metal_band, style


ACCESSORIES = {
    "EQL-AC-C01": ("pouch", "pioneer", "bars"),
    "EQL-AC-R01": ("dial", "rift", "split"),
    "EQL-AC-R02": ("rig", "bastion", "bars"),
    "EQL-AC-U01": ("compass", "rift", "diamond"),
    "EQL-AC-U02": ("buckle", "medic", "cross"),
    "EQL-CH-C01": ("knot", "pioneer", "hook"),
    "EQL-CH-R01": ("seal", "dawn", "cross"),
    "EQL-CH-U01": ("pendant", "relay", "pulse"),
    "EQL-CH-U02": ("weight", "mutant", "chevron"),
    "EQL-D10-AC": ("coil", "rift", "pulse"),
    "EQL-D10-CH": ("core", "rift", "diamond"),
    "EQL-D10-UA": ("knuckle", "rift", "ring"),
    "EQL-UA-R01": ("strap", "counter", "pulse"),
    "EQL-UA-U01": ("strap", "forest", "split"),
    "EQD20-AC-R01": ("pouch", "signalcloth", "split"),
    "EQD20-AC-R02": ("relay", "medic", "cross"),
    "EQD20-CH-R01": ("knot", "split", "bars"),
    "EQD20-CH-R02": ("core", "watch", "eye"),
    "EQD20-EP-AC01": ("coil", "phase", "split"),
    "EQD20-EP-CH01": ("core", "phase", "ring"),
    "EQD20-EP-UA01": ("knuckle", "dawn", "cross"),
    "EQD20-LG-AC01": ("dial", "graft", "stitch"),
    "EQD20-LG-CH01": ("core", "graft", "stitch"),
    "EQD20-LG-UA01": ("knuckle", "graft", "pulse"),
    "EQD20-UA-R01": ("wrap", "medic", "chevron"),
    "EQD50-AC-CALIBRATE": ("dial", "brass", "bars"),
    "EQD50-B30-AC01": ("coil", "mutant", "spore"),
    "EQD50-B30-UA01": ("knuckle", "purify", "diamond"),
    "EQD50-B40-AC01": ("coil", "break", "pulse"),
    "EQD50-B40-UA01": ("knuckle", "break", "split"),
    "EQD50-CH-RELAY": ("core", "relay", "hook"),
    "EQD50-UA-A41": ("strap", "dawn", "cross"),
    "EQD50-UA-E21": ("knuckle", "purify", "chevron"),
    "EQD50-UA-L31": ("strap", "counter", "ring"),
}


def accessory_style(item):
    shape, palette, motif = ACCESSORIES[item["id"]]
    return style(palette, motif), shape


def _pouch(draw, p, motif):
    draw.line([(10, 11), (10, 8), (13, 5), (19, 5), (22, 8), (22, 11)], fill=p.outline, width=5)
    draw.line([(10, 10), (11, 7), (14, 5), (18, 5), (21, 7)], fill=p.light, width=2)
    facet(draw, [(7, 12), (10, 9), (22, 9), (25, 12), (26, 23), (22, 27), (10, 27), (6, 23)],
          [(7, 21), (8, 13), (10, 10), (22, 10)], p)
    draw.polygon([(8, 12), (24, 12), (22, 17), (20, 18), (12, 18), (9, 16)], fill=p.shadow, outline=p.outline)
    draw.line((10, 14, 22, 14), fill=p.base)
    metal_band(draw, (13, 15, 19, 22), p)
    mark(draw, (16, 18), motif, p)
    for x in (10, 21):
        draw.line((x, 22, x, 24), fill=p.accent)


def _ring(draw, p, motif, shape):
    body = {
        "dial": [(9, 5), (21, 5), (26, 9), (28, 15), (26, 22), (21, 27), (10, 27), (5, 22), (4, 14), (6, 9)],
        "coil": [(12, 3), (19, 3), (21, 6), (25, 7), (27, 11), (26, 15), (28, 20), (24, 24), (21, 24),
                 (18, 28), (12, 28), (10, 25), (6, 24), (4, 20), (6, 16), (5, 11), (8, 7), (11, 6)],
        "compass": [(13, 3), (18, 3), (20, 7), (24, 8), (27, 13), (27, 20), (23, 25), (19, 27), (12, 27),
                    (7, 24), (4, 20), (4, 13), (8, 8), (11, 7)],
    }[shape]
    facet(draw, body, [(6, 16), (8, 10), (12, 7), (19, 7), (23, 9)], p)
    inner = [(12, 9), (20, 9), (23, 12), (24, 19), (20, 23), (11, 23), (8, 19), (8, 14)]
    draw.polygon(inner, fill=p.shadow, outline=p.outline)
    for x, y in [(15, 6), (25, 15), (16, 25), (6, 16)]:
        draw.rectangle((x, y, x + 1, y + 1), fill=p.accent)
        draw.point((x, y), fill=p.glint)
    if shape == "coil":
        draw.polygon([(12, 11), (19, 11), (22, 14), (22, 18), (19, 21), (12, 21), (10, 18), (10, 14)],
                     fill=(0, 0, 0, 0))
        draw.line((11, 18, 15, 20), fill=p.accent)
        draw.line((18, 12, 21, 13), fill=p.glint)
    elif shape == "compass":
        draw.polygon([(13, 9), (20, 11), (19, 14), (18, 21), (14, 19), (14, 16)], fill=p.base)
        draw.polygon([(19, 10), (17, 16), (11, 21), (14, 15)], fill=p.accent, outline=p.outline)
        draw.line((14, 17, 18, 11), fill=p.glint)
    else:
        mark(draw, (16, 16), motif, p, scale=2)


def _rig(draw, p, motif, shape):
    facet(draw, [(7, 8), (12, 6), (24, 6), (27, 11), (27, 24), (23, 27), (7, 27), (4, 23), (4, 12)],
          [(5, 22), (5, 13), (8, 9), (12, 7), (23, 7)], p)
    if shape == "relay":
        draw.line([(21, 15), (21, 5), (23, 3)], fill=p.outline, width=4)
        draw.line([(21, 13), (21, 5), (23, 3)], fill=p.accent)
        metal_band(draw, (8, 11, 22, 24), p)
        draw.rectangle((10, 13, 20, 19), fill=p.outline)
        mark(draw, (15, 16), motif, p)
        draw.line((12, 22, 18, 22), fill=p.accent)
    else:
        for x in (8, 13, 18):
            draw.polygon([(x, 11), (x + 2, 8), (x + 4, 11), (x + 4, 22), (x, 22)], fill=p.shadow, outline=p.outline)
            draw.line((x + 1, 12, x + 1, 19), fill=p.light)
            draw.line((x + 1, 13, x + 3, 13), fill=p.accent)
        draw.line((7, 19, 24, 19), fill=p.outline, width=3)
        draw.line((8, 19, 22, 19), fill=p.accent)


def _charm(draw, p, motif, shape):
    if shape == "knot":
        outline = [(16, 4), (11, 4), (7, 8), (7, 13), (12, 18), (19, 18), (24, 14), (24, 9), (19, 5)]
        draw.line(outline, fill=p.outline, joint="curve", width=5)
        draw.line(outline, fill=p.base, joint="curve", width=3)
        draw.line([(11, 5), (8, 8), (8, 12), (12, 16)], fill=p.light, width=1)
        draw.line([(13, 16), (11, 21), (9, 26), (10, 28)], fill=p.outline, width=5)
        draw.line([(18, 17), (21, 21), (22, 27)], fill=p.outline, width=5)
        draw.line([(13, 17), (11, 21), (10, 27)], fill=p.accent, width=2)
        draw.line([(18, 17), (21, 21), (22, 27)], fill=p.base, width=2)
        draw.polygon([(10, 13), (14, 12), (19, 13), (20, 17), (16, 21), (12, 19)],
                     fill=p.shadow, outline=p.outline)
        mark(draw, (15, 16), motif, p)
        return

    draw.line([(12, 10), (12, 6), (14, 4), (18, 4), (20, 6), (20, 10)], fill=p.outline, width=4)
    draw.line([(12, 9), (12, 6), (14, 4), (18, 4), (20, 6)], fill=p.light, width=2)
    body = {
        "seal": [(8, 11), (12, 8), (21, 8), (25, 12), (25, 21), (21, 26), (12, 26), (8, 22)],
        "pendant": [(10, 10), (15, 7), (22, 9), (26, 15), (24, 22), (17, 28), (10, 25), (7, 20)],
        "weight": [(12, 8), (20, 8), (21, 12), (26, 20), (26, 25), (23, 27), (9, 27), (6, 25), (6, 20), (11, 12)],
        "core": [(8, 13), (13, 8), (21, 7), (25, 11), (27, 17), (23, 24), (16, 28), (9, 24), (6, 19)],
    }[shape]
    facet(draw, body, [(8, 19), (9, 14), (14, 10), (20, 9)], p)
    draw.polygon([(15, 12), (21, 12), (24, 16), (20, 23), (16, 26), (11, 22), (10, 18)],
                 fill=p.shadow, outline=p.outline)
    draw.polygon([(12, 15), (15, 12), (20, 12), (17, 16), (13, 19)], fill=p.base)
    draw.line([(11, 20), (12, 16), (15, 14)], fill=p.light)
    mark(draw, (17, 18), motif, p, scale=2 if shape == "seal" else 1)
    draw.point((21, 21), fill=p.accent)


def _buckle(draw, p, motif):
    body = [(6, 9), (11, 6), (22, 6), (27, 9), (27, 22), (22, 25), (10, 25), (5, 22), (5, 11)]
    facet(draw, body, [(6, 19), (6, 11), (11, 7), (22, 7), (25, 9)], p)
    draw.rectangle((9, 10, 22, 21), fill=(0, 0, 0, 0))
    draw.line((14, 15, 23, 15), fill=p.outline, width=5)
    draw.line((15, 14, 23, 14), fill=p.accent, width=2)
    mark(draw, (9, 16), motif, p)
    draw.line((11, 23, 22, 23), fill=p.shadow)


def _hand_gear(draw, p, motif, shape):
    if shape == "knuckle":
        body = [(5, 15), (6, 11), (10, 8), (13, 8), (16, 6), (19, 7), (22, 6), (26, 8), (27, 12),
                (27, 19), (22, 25), (16, 27), (9, 24), (5, 21)]
        facet(draw, body, [(6, 18), (6, 15), (8, 11), (12, 9), (16, 8), (22, 8), (25, 9)], p)
        for x, y in ((9, 13), (14, 11), (19, 11), (24, 12)):
            draw.rectangle((x - 1, y, x + 1, y + 3), fill=p.outline)
            draw.point((x, y + 1), fill=p.glint)
        draw.polygon([(8, 19), (12, 18), (16, 20), (22, 17), (24, 19), (20, 24), (15, 25), (10, 23)], fill=p.shadow)
        mark(draw, (16, 21), motif, p)
        return

    body = [(9, 7), (15, 5), (22, 6), (27, 11), (27, 21), (24, 24), (17, 24), (14, 27),
            (8, 26), (5, 22), (5, 14)]
    facet(draw, body, [(6, 20), (6, 15), (9, 9), (15, 6), (22, 8)], p)
    draw.polygon([(12, 11), (18, 9), (24, 12), (24, 16), (20, 19), (16, 17), (13, 20), (9, 18)],
                 fill=(0, 0, 0, 0), outline=p.shadow)
    draw.line([(7, 20), (11, 23), (15, 22), (18, 19), (22, 19), (26, 17)], fill=p.outline, width=3)
    draw.line([(8, 20), (11, 22), (15, 21), (18, 18), (22, 18), (26, 16)], fill=p.light, width=2)
    mark(draw, (14, 22), motif, p)
    if shape == "wrap":
        draw.line([(10, 22), (9, 26), (11, 29)], fill=p.accent, width=2)
        draw.line([(16, 24), (17, 27), (20, 28)], fill=p.light, width=2)
    else:
        draw.line((23, 10, 25, 11), fill=p.accent, width=2)


def render(item):
    (p, motif), shape = accessory_style(item)
    image, draw = canvas()
    match shape:
        case "pouch":
            _pouch(draw, p, motif)
        case "dial" | "compass" | "coil":
            _ring(draw, p, motif, shape)
        case "rig" | "relay":
            _rig(draw, p, motif, shape)
        case "knot" | "seal" | "pendant" | "weight" | "core":
            _charm(draw, p, motif, shape)
        case "buckle":
            _buckle(draw, p, motif)
        case "knuckle" | "strap" | "wrap":
            _hand_gear(draw, p, motif, shape)
    return image
