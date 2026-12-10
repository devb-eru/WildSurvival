from .gear_colors import canvas, facet, mark, style


SERIES = {
    "EQL-D10": ("rift", "diamond"),
    "EQD20-EP-W01": ("phase", "split"),
    "EQD20-LG-W01": ("graft", "stitch"),
    "EQD50-B30-W01": ("mutant", "spore"),
    "EQD50-B40-W01": ("break", "pulse"),
}

SINGLE_WEAPONS = {
    "EQL-AX-R01": ("flare", "diamond"),
    "EQL-AX-U01": ("forest", "hook"),
    "EQL-BO-R01": ("toxin", "spore"),
    "EQL-BO-U01": ("bastion", "eye"),
    "EQL-CB-R01": ("break", "chevron"),
    "EQL-CB-U01": ("signal", "bars"),
    "EQL-DG-R01": ("toxin", "spore"),
    "EQL-DG-U01": ("flare", "stitch"),
    "EQL-ST-R01": ("dawn", "cross"),
    "EQL-ST-U01": ("cinder", "flame"),
    "EQL-SW-R01": ("rift", "hook"),
    "EQL-SW-U01": ("bastion", "chevron"),
    "EQD20-AX-R01": ("split", "bars"),
    "EQD20-BO-R01": ("relay", "split"),
    "EQD20-CB-R01": ("watch", "ring"),
    "EQD20-DG-R01": ("dawn", "stitch"),
    "EQD20-ST-R01": ("split", "bars"),
    "EQD20-SW-R01": ("watch", "split"),
    "EQD50-AX-A41": ("counter", "ring"),
    "EQD50-AX-E21": ("purify", "spore"),
    "EQD50-AX-L31": ("break", "split"),
    "EQD50-BO-A41": ("relay", "pulse"),
    "EQD50-BO-E21": ("purify", "eye"),
    "EQD50-BO-L31": ("counter", "chevron"),
    "EQD50-CB-A41": ("relay", "split"),
    "EQD50-CB-E21": ("purify", "hook"),
    "EQD50-CB-L31": ("counter", "bars"),
    "EQD50-DG-A41": ("relay", "hook"),
    "EQD50-DG-E21": ("purify", "stitch"),
    "EQD50-DG-L31": ("counter", "chevron"),
    "EQD50-ST-A41": ("relay", "ring"),
    "EQD50-ST-E21": ("purify", "cross"),
    "EQD50-ST-L31": ("counter", "split"),
    "EQD50-SW-A41": ("relay", "ring"),
    "EQD50-SW-E21": ("purify", "cross"),
    "EQD50-SW-L31": ("counter", "chevron"),
}

SHIELDS = {
    "EQL-D10-OH": ("rift", "pulse"),
    "EQL-OH-C01": ("pioneer", "bars"),
    "EQL-OH-R01": ("dawn", "cross"),
    "EQL-OH-U01": ("bastion", "chevron"),
    "EQD20-EP-OH01": ("phase", "split"),
    "EQD20-LG-OH01": ("graft", "stitch"),
    "EQD20-OH-R01": ("split", "diamond"),
    "EQD50-B30-OH01": ("mutant", "spore"),
    "EQD50-B40-OH01": ("break", "bars"),
    "EQD50-OH-INTERRUPT": ("counter", "pulse"),
    "EQD50-OH-PURIFY": ("purify", "eye"),
}

TOOL_STYLES = {
    "RI": ("pioneer", "bars"),
    "RS": ("rift", "pulse"),
    "HD": ("graft", "split"),
    "RC": ("cinder", "flame"),
}


def weapon_style(item):
    item_id = item["id"]
    if item["category"] == "gathering_tool":
        return style(*TOOL_STYLES[item_id.split("-")[-2]])
    if item_id in SHIELDS:
        return style(*SHIELDS[item_id])
    if item_id in SINGLE_WEAPONS:
        return style(*SINGLE_WEAPONS[item_id])
    if item_id.startswith("EQL-W"):
        return style("pioneer", "bars")
    for prefix, colors in SERIES.items():
        if item_id.startswith(prefix + "-"):
            return style(*colors)
    raise ValueError(f"Missing weapon art direction for {item_id}")


def _haft(draw, p, end=(24, 7)):
    x, y = end
    draw.line([(5, 27), end], fill=p.outline, width=6)
    draw.line([(5, 26), (x, y - 1)], fill=p.shadow, width=4)
    draw.line([(6, 25), (x - 1, y)], fill=p.base, width=2)
    draw.line([(3, 25), (7, 29)], fill=p.outline, width=4)
    draw.line([(4, 25), (7, 28)], fill=p.accent, width=2)
    draw.line([(9, 20), (12, 23)], fill=p.outline, width=2)
    draw.line([(11, 18), (14, 21)], fill=p.glint, width=1)


def sword(s, short=False):
    p, motif = s
    image, draw = canvas()
    _haft(draw, p, (17, 15))
    sx = 25 if short else 29
    sy = 7 if short else 3
    plate = {
        "ring": [(sx - 5, sy), (sx, sy), (sx, sy + 7), (sx - 3, sy + 8)],
        "chevron": [(sx - 4, sy + 1), (sx, sy), (sx - 1, sy + 8), (sx - 4, sy + 7)],
        "spore": [(sx - 6, sy + 1), (sx - 3, sy + 2), (sx, sy), (sx, sy + 5), (sx - 3, sy + 9)],
        "hook": [(sx - 7, sy + 4), (sx - 3, sy), (sx, sy), (sx - 1, sy + 9)],
        "split": [(sx - 6, sy + 2), (sx - 2, sy), (sx - 3, sy + 4), (sx, sy + 2), (sx - 1, sy + 8)],
    }.get(motif, [(sx - 6, sy + 2), (sx, sy), (sx - 2, sy + 8)])
    body = [(11, 17), *plate, (17, 21)]
    facet(draw, body, [(13, 17), plate[0], plate[1]], p)
    draw.polygon([(16, 19), (sx - 4, sy + 5), (sx - 2, sy + 6), (17, 20)], fill=p.shadow)
    draw.line([(15, 17), (sx - 5, sy + 5)], fill=p.glint)
    mark(draw, (20, 12) if not short else (18, 15), motif, p)
    facet(
        draw,
        [(7, 17), (9, 14), (12, 16), (14, 19), (18, 20), (20, 23), (18, 25), (14, 23), (10, 19)],
        [(8, 17), (9, 16), (13, 20), (18, 22)],
        p,
    )
    draw.point((16, 22), fill=p.accent)
    return image


def axe(s, utility=False):
    p, motif = s
    image, draw = canvas()
    _haft(draw, p, (24, 8))
    wing = {
        "diamond": [(10, 6), (14, 3), (22, 3)],
        "split": [(10, 9), (10, 5), (15, 3), (18, 5), (22, 3)],
        "spore": [(8, 10), (9, 7), (11, 4), (15, 3), (19, 4), (22, 3)],
        "ring": [(10, 10), (8, 8), (13, 4), (22, 3)],
        "hook": [(8, 9), (10, 6), (16, 5), (22, 3)],
    }.get(motif, [(9, 9), (11, 4), (17, 3), (22, 3)])
    if utility:
        wing = [(10, 12), (9, 8), (11, 5), (16, 4), (22, 4)]
    blade = [(12, 15), *wing, (27, 5), (28, 9), (24, 13), (20, 12), (16, 17), (12, 18)]
    facet(draw, blade, [(13, 15), wing[0], wing[1], (16, 5), (23, 5)], p)
    draw.polygon([(18, 8), (24, 6), (26, 7), (24, 11), (20, 11), (16, 15), (13, 16)], fill=p.shadow)
    draw.line([(13, 15), (15, 15), (19, 11)], fill=p.light)
    draw.point((13, 8), fill=p.glint)
    mark(draw, (19, 9), motif, p)
    return image


def _riser(draw, limb, p):
    draw.line(limb, fill=p.outline, width=6, joint="curve")
    draw.line(limb, fill=p.shadow, width=4, joint="curve")
    draw.line([(x - 1, y) for x, y in limb], fill=p.light, width=2, joint="curve")
    draw.line([(x + 1, y) for x, y in limb[1:-1]], fill=p.base, width=2, joint="curve")
    for x, y in (limb[1], limb[-2]):
        draw.line((x - 1, y - 1, x + 2, y + 1), fill=p.accent, width=2)
        draw.point((x, y - 1), fill=p.glint)


def bow(s, stage=-1):
    p, motif = s
    image, draw = canvas()
    flex = max(0, stage + 1)
    tip_x = 13 + flex
    grip = (23, 16)
    nock = (tip_x - 2 * flex - 1, 17)
    if motif == "eye":
        limb = [(tip_x - 2, 4), (18, 5), (22, 10), grip, (21, 22), (17, 27), (tip_x - 2, 28)]
    elif motif in {"split", "chevron", "bars"}:
        limb = [(tip_x, 6), (20, 6), (23, 11), grip, (23, 21), (20, 25), (tip_x, 26)]
    else:
        limb = [(tip_x - 1, 6), (18, 5), (22, 9), grip, (22, 23), (18, 27), (tip_x - 1, 26)]
    draw.line([limb[0], nock, limb[-1]], fill=p.light)
    if stage >= 0:
        draw.line([nock, (28, 16)], fill=p.outline, width=3)
        draw.line([nock, (27, 16)], fill=p.accent)
        draw.polygon([(25, 14), (29, 16), (25, 18)], fill=p.light, outline=p.outline)
        draw.point((27, 16), fill=p.glint)
    _riser(draw, limb, p)
    draw.line((21, 14, 25, 14), fill=p.outline, width=2)
    draw.line((21, 17, 25, 17), fill=p.outline, width=2)
    mark(draw, (22, 15), motif, p)
    return image


def crossbow(s, stage=-1, loaded=""):
    p, motif = s
    image, draw = canvas()
    flex = max(0, stage + 1) if not loaded else 3
    tips = {
        "split": ((5, 10), (26, 10)),
        "bars": ((4, 11), (27, 11)),
        "ring": ((6, 7), (25, 7)),
        "hook": ((5, 9), (26, 9)),
    }.get(motif, ((4, 8), (27, 8)))
    left, right = tips
    limb = [left, (7, 12), (11, 11), (15, 8), (20, 11), (24, 12), right]
    nock = (15, 11 + flex * 3)
    draw.line([left, nock, right], fill=p.light, width=1)
    facet(
        draw,
        [(12, 7), (18, 7), (19, 14), (18, 24), (20, 27), (18, 29), (12, 29), (10, 26), (12, 22), (11, 14)],
        [(13, 9), (13, 21), (12, 26), (13, 27), (17, 27)],
        p,
    )
    _riser(draw, limb, p)
    draw.rectangle((12, 13, 18, 20), fill=p.shadow, outline=p.outline)
    draw.line((13, 14, 13, 19), fill=p.light)
    mark(draw, (15, 23), motif, p)
    if stage >= 0:
        draw.line((15, 9, 15, nock[1]), fill=p.light)
        draw.line((13, nock[1], 17, nock[1]), fill=p.accent)
        draw.point((15, nock[1]), fill=p.glint)
    if loaded:
        draw.line([nock, (15, 4)], fill=p.outline, width=3)
        draw.line([nock, (15, 4)], fill=p.glint)
        if loaded == "firework":
            draw.polygon([(15, 2), (18, 5), (18, 12), (12, 12), (12, 5)], fill="#bd5761", outline=p.outline)
            draw.line((14, 5, 14, 10), fill="#ffceab")
            draw.line((13, 8, 17, 8), fill="#f28f6e")
        else:
            draw.polygon([(15, 3), (18, 7), (12, 7)], fill=p.light, outline=p.outline)
            draw.point((15, 5), fill=p.glint)
    return image


def staff(s):
    p, motif = s
    image, draw = canvas()
    _haft(draw, p, (21, 11))
    shape = {
        "flame": [(17, 11), (18, 8), (19, 11), (23, 4), (24, 7), (27, 4), (29, 9), (27, 14), (22, 17)],
        "cross": [(17, 11), (22, 9), (22, 5), (24, 3), (26, 3), (27, 7), (30, 8), (29, 11), (25, 12), (22, 17)],
        "split": [(17, 12), (15, 9), (17, 6), (20, 9), (24, 5), (27, 4), (29, 7), (28, 11), (24, 14), (22, 17)],
        "ring": [(17, 11), (19, 6), (24, 3), (28, 5), (30, 8), (29, 12), (25, 15), (22, 17)],
        "bars": [(17, 12), (16, 8), (19, 4), (25, 3), (29, 7), (29, 12), (26, 15), (22, 17)],
    }.get(motif, [(17, 12), (17, 8), (21, 4), (26, 4), (29, 7), (29, 11), (24, 16), (22, 17)])
    facet(draw, shape, [shape[0], shape[1], shape[2], shape[3]], p)
    draw.polygon([(19, 10), (22, 6), (25, 6), (27, 9), (25, 13), (22, 14)], fill=p.shadow, outline=p.outline)
    mark(draw, (23, 10), motif, p)
    return image


def shield(s):
    p, motif = s
    image, draw = canvas()
    shapes = {
        "cross": [(8, 4), (23, 4), (27, 8), (27, 21), (23, 23), (16, 28), (9, 23), (5, 21), (5, 8)],
        "split": [(5, 7), (11, 4), (21, 4), (27, 7), (27, 22), (16, 28), (5, 22)],
        "spore": [(8, 4), (23, 4), (27, 7), (25, 11), (27, 13), (27, 22), (22, 25), (16, 29), (8, 25), (5, 22), (5, 8)],
        "pulse": [(6, 6), (13, 4), (20, 4), (26, 7), (27, 21), (22, 25), (16, 29), (10, 25), (5, 21), (5, 8)],
    }
    body = shapes.get(motif, [(5, 6), (9, 4), (23, 4), (27, 6), (27, 21), (23, 25), (16, 29), (9, 25), (5, 21)])
    facet(draw, body, [(6, 20), (6, 8), (9, 5), (22, 5)], p)
    draw.polygon([(8, 8), (23, 8), (24, 21), (16, 26), (8, 21)], fill=p.shadow, outline=p.outline)
    draw.polygon([(9, 9), (22, 9), (22, 18), (16, 23), (9, 20)], fill=p.base)
    draw.line([(10, 10), (10, 16), (12, 17)], fill=p.light)
    draw.line([(21, 18), (20, 21), (16, 24)], fill=p.outline)
    mark(draw, (16, 15), motif, p, scale=2)
    for at in ((8, 7), (24, 7), (8, 21), (24, 21)):
        draw.point(at, fill=p.glint)
    return image


def shield_uv(s):
    p, motif = s
    image, draw = canvas((64, 64))
    # Java 26.1.2 ShieldModel. Plate 12×22×1 at (0,0), grip 2×6×6 at (26,0).
    draw.rectangle((1, 0, 24, 0), fill=p.shadow)
    draw.rectangle((0, 1, 25, 22), fill=p.shadow)
    draw.rectangle((1, 1, 12, 22), fill=p.base, outline=p.outline)
    draw.rectangle((2, 2, 11, 21), outline=p.light)
    draw.line([(3, 19), (6, 21), (10, 18)], fill=p.shadow)
    draw.line((2, 4, 2, 13), fill=p.glint)
    mark(draw, (6, 10), motif, p)
    for at in ((2, 2), (11, 2), (2, 21), (11, 21)):
        draw.point(at, fill=p.accent)
    draw.rectangle((14, 1, 25, 22), fill=p.shadow, outline=p.outline)
    for x in (16, 19, 22):
        draw.line((x, 3, x, 20), fill=p.base)
    draw.rectangle((32, 0, 35, 5), fill=p.shadow)
    draw.rectangle((26, 6, 41, 11), fill=p.outline)
    draw.rectangle((27, 7, 40, 10), fill="#765855")
    draw.line((29, 7, 38, 7), fill="#b38b70")
    return image


def gathering_tool(s, variant):
    if variant == "AXE":
        return axe(s, utility=True)
    p, motif = s
    image, draw = canvas()
    _haft(draw, p, (22, 10))
    if variant == "PICKAXE":
        facet(
            draw,
            [(6, 11), (8, 7), (13, 4), (21, 4), (27, 7), (30, 12), (30, 17), (26, 14), (24, 10), (20, 8), (15, 8), (10, 10)],
            [(8, 9), (13, 5), (20, 5), (26, 8), (29, 12)],
            p,
        )
        draw.line([(10, 8), (15, 6), (22, 6), (26, 10)], fill=p.shadow, width=2)
        mark(draw, (20, 8), motif, p)
    elif variant == "SHOVEL":
        facet(
            draw,
            [(15, 13), (17, 7), (20, 4), (27, 3), (29, 5), (29, 12), (26, 16), (22, 18), (18, 17)],
            [(16, 13), (18, 8), (20, 5), (26, 4)],
            p,
        )
        draw.polygon([(20, 15), (26, 10), (27, 13), (23, 16)], fill=p.shadow)
        mark(draw, (23, 10), motif, p)
    elif variant == "HOE":
        facet(
            draw,
            [(12, 5), (14, 3), (20, 4), (25, 7), (29, 10), (29, 14), (25, 18), (22, 18),
             (23, 15), (25, 12), (23, 10), (19, 8), (14, 8)],
            [(13, 5), (15, 4), (20, 5), (24, 8), (28, 11), (28, 13)],
            p,
        )
        draw.line([(16, 7), (20, 7), (23, 9), (26, 11), (26, 13)], fill=p.shadow)
        draw.line((24, 16, 27, 14), fill=p.glint)
        mark(draw, (22, 8), motif, p)
    else:
        raise ValueError(f"Unknown gathering tool {variant!r}")
    return image


def render(item):
    s = weapon_style(item)
    match item["category"]:
        case "sword":
            return sword(s)
        case "axe":
            return axe(s)
        case "bow":
            return bow(s)
        case "crossbow":
            return crossbow(s)
        case "dagger":
            return sword(s, short=True)
        case "shield":
            return shield(s)
        case "staff":
            return staff(s)
        case "gathering_tool":
            return gathering_tool(s, item["id"].rsplit("-", 1)[-1])
        case _:
            raise ValueError(f"Unknown weapon category {item['category']!r}")


def render_states(item):
    match item["category"]:
        case "bow":
            s = weapon_style(item)
            return {f"pulling_{stage}": bow(s, stage) for stage in range(3)}
        case "crossbow":
            s = weapon_style(item)
            states = {f"pulling_{stage}": crossbow(s, stage) for stage in range(3)}
            states["arrow"] = crossbow(s, loaded="arrow")
            states["firework"] = crossbow(s, loaded="firework")
            return states
        case "shield":
            return {"shield": shield_uv(weapon_style(item))}
        case _:
            return {}
