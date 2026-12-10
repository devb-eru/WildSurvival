"""Pixel icons for Season 1 materials, proofs, supplies, and portable devices."""

from PIL import Image, ImageDraw


PALETTES = {
    # Outer edge, shadow, side, face, and specular highlight.
    "oak": ("#211a20", "#4b2e29", "#865039", "#c38451", "#ebbc78"),
    "cedar": ("#241b25", "#472936", "#855052", "#bc735a", "#eca176"),
    "stone": ("#1e242f", "#3c475c", "#5f6c7a", "#879c9e", "#bfc8bc"),
    "basalt": ("#1b2130", "#373649", "#595066", "#7b6c81", "#bba5ae"),
    "coal": ("#151925", "#2a2e40", "#434758", "#65657a", "#9e8d9d"),
    "iron": ("#252632", "#49485a", "#776b77", "#aaa5aa", "#e5d9cb"),
    "steel": ("#1d2735", "#3a4d62", "#627a88", "#91a7a6", "#d3ded0"),
    "copper": ("#2b1b28", "#5a2c35", "#9c4b40", "#d67a53", "#f6b37a"),
    "gold": ("#33222b", "#694135", "#a96935", "#e4a44c", "#ffe191"),
    "linen": ("#332a35", "#654851", "#947267", "#c5aa92", "#f0e3c1"),
    "medical": ("#242735", "#4d4558", "#777280", "#aaa8ac", "#ece8d0"),
    "brick": ("#321c29", "#692937", "#a5484b", "#d57362", "#ffc18b"),
    "blood": ("#311b29", "#602738", "#9f4256", "#d66576", "#ffae9f"),
    "plum": ("#291b37", "#523050", "#92567d", "#c775ac", "#f9accd"),
    "violet": ("#292038", "#4d3367", "#79529e", "#ac78ce", "#e2b6f2"),
    "signal": ("#1f233d", "#3f3d67", "#6169a2", "#8e93ce", "#d1c8ff"),
    "sea": ("#182a34", "#2e4956", "#407580", "#69a6ac", "#abe1d9"),
    "moss": ("#202c2a", "#37513f", "#5c7850", "#8dac61", "#cadd8c"),
    "toxin": ("#262b2a", "#4b5038", "#6d7942", "#a2ac51", "#e0dc84"),
    "purify": ("#1b2b38", "#315659", "#548478", "#86c1a1", "#d1edba"),
    "bio": ("#242a32", "#494e61", "#607e7e", "#83a38a", "#c3daab"),
    "cool": ("#1d2b3a", "#324a69", "#567eaa", "#86b3c6", "#c6e6e0"),
    "honey": ("#372331", "#6f4e46", "#a57456", "#d89b64", "#ffd59a"),
}


class PixelIcon:
    def __init__(self, palette):
        self.image = Image.new("RGBA", (32, 32))
        self.draw = ImageDraw.Draw(self.image)
        self.ink = PALETTES[palette]

    def polygon(self, points, shade, *, edge=None):
        self.draw.polygon(
            points, fill=self.ink[shade],
            outline=None if edge is None else self.ink[edge],
        )

    def box(self, coords, shade):
        self.draw.rectangle(coords, fill=self.ink[shade])

    def line(self, points, shade, width=1):
        self.draw.line(points, fill=self.ink[shade], width=width)

    def glyph(self, key, origin, *, shade=4, scale=1):
        x, y = origin
        for row, pixels in enumerate(GLYPHS[key]):
            for col, on in enumerate(pixels):
                if on == "#":
                    left, top = x + col * scale, y + row * scale
                    self.box((left, top, left + scale - 1, top + scale - 1), shade)


GLYPHS = {
    "wave": ("....#..", "...#.#.", "##.#.#.", "..#...#"),
    "cross": ("..##..", "..##..", "######", "######", "..##..", "..##.."),
    "bolt": ("...##", "..##.", ".###.", "..##.", ".##..", "##..."),
    "nodes": ("##...##", ".#...#.", "..###..", "...#...", "..###.."),
    "stem": ("..#..", "..#..", "#.#.#", ".###.", "..#.."),
    "focus": ("##..##", "#....#", "..##..", "..##..", "#....#", "##..##"),
    "pulse": ("...#...", "..##...", "###.###", "....##.", "....#.."),
    "rune": (".###.", ".#.#.", "..#..", ".#.#.", "#####"),
    "crack": (".##.", "..#.", ".##.", ".#..", "##..", "#..."),
    "grip": ("##.##", "##.##", ".....", "##.##", "##.##"),
    "hook": ("####.", "...#.", "...#.", "#..#.", ".###."),
    "bars": ("#.#.#", "#.#.#", "#.#.#", "#.#.#", "#.#.#"),
    "drop": ("..#..", ".###.", ".###.", "#####", "#####", ".###."),
    "seam": ("##...", "..##.", "...##", "..##.", "##..."),
    "lock": (".###.", ".#.#.", "#####", "##.##", "#####"),
    "leaf": ("....##", "..####", ".###..", ".##...", "##...."),
    "shell": ("..###..", ".#...#.", "#.#.#.#", "#.....#", ".#####."),
    "diamond": ("..#..", ".#.#.", "#.#.#", ".#.#.", "..#.."),
    "band": ("#####", ".....", ".###.", ".....", "#####"),
    "arrow": ("..#..", ".###.", "#####", "..#..", "..#.."),
}


def stack(icon, profile, count=2):
    """Offset slices establish volume even for small, muted building materials."""
    top, right, end = profile
    for index in range(count - 1, -1, -1):
        x_shift = index * 2
        y_shift = index * 4
        outline = [
            (x + x_shift, y + y_shift)
            for x, y in (*top, *right, *end)
        ]
        icon.polygon(outline, 1, edge=0)
        for face, shade in ((top, 3), (right, 2), (end, 1)):
            icon.polygon([(x + x_shift, y + y_shift) for x, y in face], shade)
        icon.line([(x + x_shift + 1, y + y_shift + 1) for x, y in top[:2]], 4)


def stock(icon, variant):
    if variant in {"wood", "hardwood"}:
        icon.polygon([(4, 17), (15, 7), (24, 7), (28, 12), (28, 19),
                      (17, 26), (7, 26), (3, 22)], 1, edge=0)
        icon.polygon([(5, 16), (15, 8), (23, 8), (25, 11), (14, 19), (7, 20)], 3)
        icon.polygon([(15, 20), (26, 12), (27, 18), (17, 25), (14, 24)], 2)
        icon.line([(7, 16), (17, 9), (22, 9)], 4)
        icon.line([(16, 21), (21, 16), (24, 15)], 1)
        icon.polygon([(4, 19), (8, 15), (13, 17), (15, 23),
                      (11, 26), (6, 25), (4, 22)], 3, edge=0)
        icon.line([(6, 21), (8, 18), (11, 19), (12, 22), (9, 24), (7, 23)], 1)
        icon.box((8, 21, 10, 22), 4)
        if variant == "hardwood":
            icon.polygon([(5, 13), (12, 8), (18, 8), (14, 11),
                          (12, 11), (8, 16)], 4, edge=0)
            icon.polygon([(19, 19), (26, 14), (28, 18), (28, 22),
                          (24, 24), (24, 20), (21, 22)], 3, edge=0)
        return

    if variant in {"stone", "coal", "aggregate", "sintered"}:
        icon.polygon([(4, 18), (9, 14), (13, 15), (16, 20), (14, 25),
                      (6, 26), (3, 23)], 2, edge=0)
        icon.polygon([(6, 19), (9, 15), (13, 16), (14, 19), (10, 22), (6, 22)], 3)
        icon.polygon([(12, 11), (18, 6), (24, 8), (28, 14), (27, 21),
                      (22, 25), (15, 23), (10, 18)], 2, edge=0)
        icon.polygon([(13, 12), (19, 7), (24, 9), (26, 13),
                      (21, 17), (16, 16)], 3)
        icon.line([(15, 12), (19, 9), (23, 10)], 4)
        icon.line([(20, 20), (23, 20), (26, 16)], 1)
        if variant == "coal":
            icon.polygon([(18, 12), (21, 10), (24, 10), (21, 13), (20, 17)], 2)
            icon.box((11, 19, 12, 20), 4)
        elif variant == "aggregate":
            icon.glyph("grip", (18, 13), shade=1)
            icon.box((7, 23, 10, 24), 4)
        elif variant == "sintered":
            icon.line([(19, 9), (21, 13), (20, 17), (23, 21)], 1, 2)
            icon.box((10, 18, 11, 19), 4)
        else:
            icon.line([(16, 14), (18, 18), (15, 21)], 1)
        return

    if variant == "plate":
        stack(icon, ([(4, 13), (17, 7), (26, 11), (13, 18)],
                     [(13, 18), (26, 11), (26, 15), (13, 22)],
                     [(4, 13), (13, 18), (13, 22), (4, 17)]))
        icon.box((11, 13, 12, 14), 1)
        icon.box((20, 11, 21, 12), 1)
        return

    stack(icon, ([(5, 12), (18, 7), (25, 10), (24, 14), (11, 19), (5, 17)],
                 [(11, 19), (24, 14), (25, 10), (25, 16), (12, 21)],
                 [(5, 12), (5, 17), (11, 19), (12, 21), (5, 19)]))
    marks = {
        "iron": ("seam", (12, 11)), "copper": ("bolt", (15, 10)),
        "gold": ("diamond", (14, 10)), "dense": ("bars", (15, 11)),
        "refined": ("focus", (13, 10)), "reinforced": ("grip", (14, 10)),
    }
    shape, origin = marks[variant]
    icon.glyph(shape, origin, shade=1)


def crystal(icon, variant):
    outlines = {
        "amethyst": [(4, 24), (4, 17), (9, 12), (13, 14), (15, 7), (21, 4),
                     (26, 8), (25, 16), (28, 18), (26, 24), (13, 28)],
        "magic": [(5, 15), (12, 8), (17, 4), (25, 10), (27, 17),
                  (21, 24), (15, 28), (9, 24)],
        "mutation": [(4, 19), (9, 8), (17, 5), (16, 13), (24, 7), (26, 13),
                     (23, 20), (29, 19), (27, 25), (18, 28), (10, 25)],
        "refined": [(6, 20), (11, 11), (22, 5), (25, 8), (25, 15),
                    (19, 25), (11, 28), (7, 25)],
        "catalyst": [(4, 16), (8, 10), (15, 9), (19, 5), (26, 10), (28, 16),
                     (25, 24), (20, 27), (9, 25)],
        "crude": [(4, 22), (4, 17), (9, 13), (13, 15), (16, 9), (20, 7),
                  (25, 11), (24, 16), (28, 19), (26, 25), (17, 27), (9, 27)],
        "memory": [(4, 20), (7, 12), (12, 9), (15, 11), (18, 6), (23, 4),
                   (27, 9), (25, 19), (22, 24), (16, 25), (10, 28), (6, 25)],
    }
    icon.polygon(outlines[variant], 2, edge=0)
    icon.polygon({
        "amethyst": [(10, 23), (15, 11), (21, 5), (24, 9), (20, 17), (17, 24)],
        "magic": [(7, 15), (17, 5), (24, 11), (22, 16), (13, 21)],
        "mutation": [(6, 18), (10, 10), (15, 7), (13, 16), (21, 10), (23, 11),
                     (19, 19), (17, 24), (12, 24)],
        "refined": [(8, 20), (12, 12), (21, 6), (23, 10), (20, 16), (13, 23)],
        "catalyst": [(6, 16), (9, 11), (15, 10), (20, 6), (25, 11),
                     (25, 15), (15, 19), (10, 22)],
        "crude": [(6, 18), (9, 14), (12, 16), (15, 17), (18, 10), (22, 9),
                  (23, 13), (20, 20), (10, 25), (7, 24)],
        "memory": [(7, 19), (9, 12), (13, 11), (15, 14), (20, 7), (23, 5),
                   (25, 9), (20, 18), (16, 21), (9, 24)],
    }[variant], 3)
    icon.line({
        "amethyst": [(16, 13), (20, 7), (22, 8)],
        "magic": [(10, 14), (17, 7), (19, 8)],
        "mutation": [(8, 18), (11, 11), (13, 10)],
        "refined": [(10, 17), (14, 12), (20, 8)],
        "catalyst": [(9, 14), (12, 12), (17, 11), (20, 8)],
        "crude": [(17, 16), (19, 11), (21, 11)],
        "memory": [(17, 14), (21, 8), (23, 7)],
    }[variant], 4, 2)
    accents = {
        "amethyst": ("stem", (17, 16)), "magic": ("rune", (14, 15)),
        "mutation": ("crack", (12, 17)), "refined": ("arrow", (14, 14)),
        "catalyst": ("cross", (15, 15)), "crude": ("grip", (16, 19)),
        "memory": ("wave", (13, 17)),
    }
    key, origin = accents[variant]
    icon.glyph(key, origin, shade=1 if variant in {"amethyst", "mutation", "crude"} else 4)
    if variant in {"crude", "amethyst", "memory"}:
        icon.box((7, 21, 8, 22), 4)


def cloth(icon, variant):
    if variant in {"fiber", "elastic_fiber", "bandage", "tourniquet"}:
        icon.polygon([(4, 19), (7, 14), (12, 14), (17, 8), (24, 7),
                      (28, 11), (28, 16), (22, 21), (17, 22), (12, 26),
                      (6, 26), (4, 24)], 1, edge=0)
        icon.polygon([(5, 20), (8, 16), (12, 16), (18, 10), (24, 8),
                      (27, 11), (26, 15), (21, 19), (15, 21),
                      (12, 25), (6, 25), (5, 23)], 3)
        icon.line([(8, 18), (13, 18), (19, 13), (24, 11), (26, 12)], 4, 2)
        icon.line([(7, 23), (12, 23), (17, 19), (22, 17)], 2)
        endings = {
            "fiber": ([(15, 19), (20, 24), (27, 22)], "seam"),
            "elastic_fiber": ([(13, 20), (20, 26), (26, 23)], "bars"),
            "bandage": ([(14, 20), (19, 25), (26, 25)], "cross"),
            "tourniquet": ([(14, 19), (19, 25), (26, 23)], "lock"),
        }
        tip, motif = endings[variant]
        icon.line(tip, 0, 5)
        icon.line(tip, 2, 3)
        icon.glyph(motif, (18, 12), shade=4 if variant in {"bandage", "tourniquet"} else 1)
        if variant == "elastic_fiber":
            icon.line([(7, 22), (11, 20), (13, 22), (17, 16)], 4)
        return

    shapes = {
        "leather": [(4, 10), (11, 11), (16, 5), (24, 6), (26, 15),
                    (29, 18), (23, 26), (16, 25), (10, 28), (3, 22), (8, 16)],
        "cloth": [(3, 11), (9, 8), (16, 10), (21, 6), (28, 8),
                  (26, 23), (20, 27), (13, 23), (7, 26), (6, 16)],
        "weave": [(4, 20), (8, 14), (10, 10), (18, 5), (23, 9),
                  (28, 15), (24, 21), (21, 27), (13, 26), (10, 23)],
    }
    icon.polygon(shapes[variant], 3, edge=0)
    icon.polygon([(8, 15), (14, 12), (19, 14), (25, 11), (25, 20),
                  (21, 24), (15, 21), (9, 24)], 2)
    icon.line([(9, 12), (15, 13), (20, 10), (24, 10)], 4, 2)
    if variant == "leather":
        icon.line([(11, 24), (13, 21), (18, 21), (22, 18)], 1, 2)
        icon.box((22, 15, 23, 16), 4)
    else:
        for x, y in ((10, 16), (15, 15), (20, 17), (14, 20)):
            icon.glyph("seam" if variant == "cloth" else "band", (x, y), shade=4)


def pouch(icon, variant):
    shape = {
        "ration": [(5, 15), (8, 11), (20, 7), (25, 9), (28, 17),
                   (26, 24), (21, 28), (8, 26), (4, 22)],
        "field_ration": [(6, 8), (14, 9), (21, 5), (26, 8), (28, 18),
                         (25, 25), (19, 28), (9, 26), (4, 22)],
        "repair": [(4, 13), (5, 9), (10, 7), (12, 4), (20, 4), (22, 9),
                   (27, 9), (28, 15), (28, 25), (24, 27), (7, 26), (4, 22)],
        "craft": [(7, 10), (13, 7), (14, 4), (20, 6), (23, 11), (27, 13),
                  (28, 23), (23, 28), (11, 28), (4, 23), (5, 16)],
    }[variant]
    icon.polygon(shape, 1, edge=0)
    icon.polygon([(6, 14), (12, 10), (23, 9), (26, 14), (24, 20),
                  (13, 20), (9, 19), (6, 20)], 3)
    icon.polygon([(9, 19), (14, 20), (24, 19), (26, 21), (23, 25), (10, 25)], 2)
    icon.line([(8, 15), (14, 12), (22, 11), (24, 13)], 4, 2)
    mark = {"ration": "leaf", "field_ration": "band", "repair": "hook", "craft": "grip"}
    icon.box((13, 15, 21, 23), 0)
    icon.box((14, 16, 20, 22), 2)
    icon.glyph(mark[variant], (14, 17))
    icon.box((7, 21, 8, 22), 4)
    if variant == "repair":
        icon.line([(10, 8), (12, 6), (19, 6), (21, 8)], 4, 2)
    if variant == "field_ration":
        icon.line([(7, 10), (11, 11), (22, 7)], 4)


def organic(icon, variant):
    shapes = {
        "tissue": [(4, 20), (7, 13), (12, 12), (16, 7), (21, 7), (28, 14),
                   (24, 17), (27, 22), (22, 26), (13, 26), (8, 28)],
        "vital": [(4, 20), (8, 14), (11, 11), (10, 7), (15, 4), (21, 7),
                  (25, 11), (24, 15), (29, 19), (24, 25), (16, 27), (8, 25)],
        "medium": [(5, 20), (7, 14), (13, 7), (20, 6), (25, 9), (27, 17),
                   (26, 24), (22, 28), (10, 26)],
        "gel": [(4, 21), (5, 16), (10, 12), (13, 12), (16, 7), (23, 7),
                (25, 13), (29, 17), (29, 23), (25, 26), (8, 26)],
        "bio_medium": [(4, 22), (6, 13), (10, 9), (20, 7), (26, 12),
                       (28, 18), (25, 26), (18, 28), (9, 26)],
    }
    icon.polygon(shapes[variant], 1, edge=0)
    icon.polygon([(6, 18), (10, 14), (14, 15), (17, 10), (23, 10),
                  (25, 16), (23, 22), (18, 24), (11, 23), (7, 22)], 3)
    icon.line([(10, 16), (13, 17), (17, 13), (21, 12)], 4, 2)
    icon.line([(10, 21), (14, 22), (18, 19), (22, 20)], 2, 2)
    key = {"tissue": "crack", "vital": "pulse", "medium": "drop", "gel": "cross", "bio_medium": "leaf"}
    icon.glyph(key[variant], (15, 15), shade=1)
    icon.box((8, 20, 9, 21), 4)
    if variant == "vital":
        icon.line([(12, 9), (15, 6), (19, 8)], 4)
    if variant == "gel":
        icon.box((25, 20, 26, 21), 4)


def herb(icon, _):
    icon.polygon([(4, 24), (10, 17), (6, 17), (4, 9), (12, 9), (16, 13),
                  (16, 8), (23, 4), (29, 6), (26, 13), (20, 17), (24, 17),
                  (26, 22), (20, 26), (12, 24), (8, 28)], 2, edge=0)
    icon.polygon([(7, 11), (11, 11), (15, 15), (12, 17), (8, 15)], 3)
    icon.polygon([(17, 12), (19, 8), (25, 6), (27, 7), (24, 11), (19, 14)], 3)
    icon.polygon([(15, 20), (22, 18), (24, 21), (20, 24), (14, 24)], 3)
    icon.line([(8, 24), (14, 18), (17, 16), (22, 10)], 4, 2)


def vial(icon, variant):
    if variant in {"antidote", "stim"}:
        icon.polygon([(3, 23), (8, 18), (13, 18), (12, 15), (19, 8),
                      (19, 6), (22, 3), (28, 7), (26, 10), (24, 10),
                      (24, 13), (16, 22), (13, 21), (6, 27)], 1, edge=0)
        icon.polygon([(13, 16), (21, 8), (25, 11), (16, 21)], 3, edge=0)
        icon.line([(15, 16), (21, 10)], 4, 2)
        icon.line([(19, 13), (22, 15)], 1, 2)
        icon.line([(6, 24), (11, 19)], 3, 2)
        icon.box((23, 6, 25, 7), 4)
        if variant == "stim":
            icon.glyph("bolt", (19, 12))
        else:
            icon.box((7, 22, 8, 24), 4)
        return

    if variant in {"toxin", "thermal", "hematic", "neural"}:
        icon.polygon([(8, 24), (8, 11), (10, 9), (10, 5), (21, 5),
                      (22, 9), (24, 11), (24, 24), (21, 27), (11, 27)], 1, edge=0)
        icon.box((10, 11, 22, 23), 2)
        icon.polygon([(10, 16), (13, 14), (18, 17), (22, 15), (22, 23),
                      (20, 25), (11, 25), (10, 23)], 3)
        icon.box((11, 6, 20, 8), 3)
        icon.box((11, 6, 18, 6), 4)
        icon.line([(11, 12), (11, 18)], 4, 2)
        icon.box((19, 21, 21, 23), 4)
        pictogram = {"toxin": "drop", "thermal": "bolt", "hematic": "pulse", "neural": "nodes"}
        icon.glyph(pictogram[variant], (13, 17), shade=1)
        return

    containers = {
        "ampoule": [(8, 24), (8, 19), (12, 15), (14, 12), (14, 7),
                    (16, 4), (19, 5), (19, 13), (24, 19), (25, 24), (21, 28), (12, 28)],
        "bio_ampoule": [(5, 22), (8, 16), (11, 13), (11, 8), (14, 5), (21, 6),
                        (22, 12), (25, 16), (27, 20), (25, 26), (18, 28), (11, 26)],
        "stabilizer": [(8, 18), (11, 12), (10, 7), (14, 5), (23, 7), (22, 12),
                       (25, 17), (25, 24), (21, 27), (10, 26), (7, 23)],
        "salve": [(5, 17), (7, 11), (11, 8), (23, 8), (27, 13),
                  (27, 23), (23, 26), (8, 26), (4, 23)],
    }
    icon.polygon(containers[variant], 1, edge=0)
    icon.polygon([(9, 19), (14, 15), (16, 16), (21, 15), (24, 20),
                  (23, 24), (20, 26), (12, 25), (9, 23)], 3)
    icon.line([(10, 20), (14, 17), (18, 18), (21, 17)], 4, 2)
    icon.box((12, 21, 14, 23), 4)
    icon.glyph({"ampoule": "cross", "bio_ampoule": "shell", "stabilizer": "nodes",
                "salve": "focus"}[variant], (16, 19), shade=1)
    if variant == "salve":
        icon.polygon([(7, 12), (12, 9), (23, 9), (25, 12),
                      (24, 15), (9, 16)], 2, edge=0)
        icon.line([(10, 12), (14, 10), (22, 10)], 4)
    else:
        icon.box((15, 7, 18, 11), 3)
        icon.box((16, 7, 17, 9), 4)


def powder(icon, variant):
    shapes = {
        "circuit": [(4, 24), (4, 19), (9, 17), (13, 12), (18, 15),
                    (20, 12), (24, 16), (27, 16), (29, 23), (24, 27), (9, 27)],
        "rift": [(3, 22), (7, 18), (12, 18), (18, 12), (22, 14),
                 (25, 12), (27, 17), (29, 20), (27, 24), (23, 23),
                 (17, 25), (10, 28), (5, 26)],
        "pattern": [(4, 21), (9, 15), (13, 16), (16, 11), (20, 10),
                    (22, 14), (26, 16), (29, 22), (25, 26), (11, 27), (6, 25)],
    }
    icon.polygon(shapes[variant], 1, edge=0)
    icon.polygon([(6, 22), (11, 19), (15, 15), (19, 18), (22, 16),
                  (26, 20), (25, 23), (19, 22), (10, 26), (6, 25)], 3)
    mark = {"circuit": "nodes", "rift": "crack", "pattern": "seam"}[variant]
    icon.glyph(mark, (13, 17), shade=1)
    icon.box((8, 22, 9, 23), 4)
    icon.box((22, 19, 23, 20), 4)
    specks = {
        "circuit": [(9, 10, 11, 12), (19, 8, 20, 10), (25, 11, 26, 12)],
        "rift": [(8, 12, 10, 13), (12, 8, 13, 9), (24, 7, 25, 9)],
        "pattern": [(8, 11, 9, 12), (15, 7, 17, 8), (24, 10, 26, 11)],
    }
    for coords in specks[variant]:
        icon.box(coords, 2)
    icon.box((18, 21, 19, 22), 4)


def coil(icon, variant):
    profile = [(3, 20), (7, 15), (10, 15), (17, 8), (19, 6), (25, 6),
               (28, 10), (28, 14), (23, 18), (20, 18), (14, 24), (8, 28),
               (4, 26)]
    icon.polygon(profile, 1, edge=0)
    icon.polygon([(7, 19), (17, 9), (21, 8), (25, 10), (24, 14),
                  (14, 23), (8, 25), (6, 23)], 2)
    if variant == "raw":
        for x, y in ((7, 18), (10, 15), (13, 12), (16, 9)):
            icon.line([(x, y), (x + 1, y - 1), (x + 6, y + 4), (x + 6, y + 6)], 3, 2)
            icon.box((x + 1, y - 1, x + 2, y), 4)
    else:
        icon.line([(7, 21), (16, 12), (21, 11)], 4, 2)
        icon.line([(11, 24), (18, 17), (24, 15)], 4, 2)
        icon.glyph("wave", (14, 12), shade=1)
    icon.polygon([(3, 23), (5, 21), (10, 23), (9, 27), (5, 27)], 3, edge=0)
    icon.polygon([(21, 8), (24, 6), (27, 8), (28, 11), (25, 14)], 3, edge=0)
    icon.line([(23, 8), (25, 8), (26, 10)], 4, 2)


def circuit(icon, variant):
    shape = {
        "power": [(4, 16), (4, 11), (8, 8), (12, 8), (14, 5), (22, 5),
                  (25, 9), (28, 10), (28, 23), (24, 26), (20, 26), (18, 28), (8, 27), (4, 22)],
        "purify": [(5, 11), (10, 7), (16, 7), (19, 4), (25, 7), (26, 14),
                   (28, 17), (27, 24), (21, 27), (14, 25), (9, 27), (4, 22)],
        "precision": [(4, 18), (8, 10), (16, 7), (18, 5), (26, 9), (26, 15),
                      (29, 17), (25, 24), (16, 27), (13, 24), (7, 26), (4, 23)],
        "neural": [(3, 21), (9, 16), (8, 11), (13, 6), (19, 7), (21, 5),
                   (27, 6), (28, 12), (24, 16), (28, 20), (24, 24),
                   (17, 23), (12, 28), (7, 27)],
        "status": [(5, 13), (9, 9), (18, 6), (24, 6), (27, 10), (27, 22),
                   (24, 26), (9, 27), (5, 24)],
        "resonance": [(5, 19), (7, 13), (12, 12), (16, 6), (21, 6), (25, 12),
                      (22, 15), (28, 18), (27, 25), (21, 27), (12, 24), (8, 26)],
        "neural_residue": [(4, 12), (10, 7), (16, 9), (21, 5), (28, 9),
                           (24, 14), (28, 20), (27, 24), (20, 25), (16, 28), (9, 26), (5, 22)],
    }[variant]
    icon.polygon(shape, 1, edge=0)
    icon.polygon([(7, 15), (11, 10), (20, 10), (24, 9), (24, 16), (26, 20),
                  (22, 24), (14, 23), (10, 24), (7, 21)], 2)
    icon.line([(8, 15), (12, 12), (18, 12), (21, 10)], 4)
    icon.line([(8, 21), (13, 21), (16, 17), (22, 17), (24, 15)], 1, 2)
    icon.box((7, 20, 9, 22), 4)
    icon.box((22, 11, 23, 12), 4)
    if variant == "power":
        for x, y in ((12, 13), (18, 12), (12, 19), (18, 18)):
            icon.box((x, y, x + 4, y + 4), 0)
            icon.box((x + 1, y + 1, x + 3, y + 3), 3)
            icon.box((x + 1, y + 1, x + 2, y + 1), 4)
        icon.line([(8, 20), (10, 20), (11, 22), (15, 24), (21, 24)], 4)
        return
    if variant == "purify":
        icon.polygon([(10, 16), (16, 10), (23, 13), (24, 19),
                      (18, 24), (11, 21)], 0)
        icon.polygon([(12, 16), (17, 12), (22, 14), (22, 18),
                      (18, 22), (13, 20)], 3)
        icon.glyph("cross", (14, 14))
        icon.box((9, 20, 10, 22), 4)
        return
    if variant == "status":
        icon.polygon([(9, 14), (21, 10), (24, 13), (24, 21), (10, 24)], 0)
        icon.line([(11, 16), (21, 13)], 3)
        icon.line([(11, 19), (21, 16)], 3)
        icon.line([(11, 22), (21, 19)], 3)
        for x, y in ((12, 15), (15, 17), (19, 19)):
            icon.box((x, y, x + 2, y + 2), 4)
        return

    key = {"precision": "focus", "neural": "nodes",
           "resonance": "wave", "neural_residue": "pulse"}[variant]
    icon.polygon([(11, 17), (15, 13), (21, 14), (23, 18),
                  (19, 22), (13, 22)], 1, edge=0)
    icon.glyph(key, (14, 15), shade=4)


def lens(icon, variant):
    shape = {
        "calibrated": [(3, 17), (5, 12), (10, 7), (22, 6), (28, 11),
                       (28, 18), (23, 23), (12, 26), (6, 24)],
        "signal": [(4, 14), (8, 10), (14, 10), (18, 5), (26, 7), (28, 13),
                   (25, 18), (22, 26), (14, 27), (9, 25), (4, 21)],
    }[variant]
    icon.polygon(shape, 1, edge=0)
    icon.polygon([(7, 14), (11, 10), (21, 9), (25, 12), (25, 17),
                  (21, 21), (13, 23), (8, 21)], 2, edge=0)
    icon.polygon([(10, 15), (14, 11), (21, 11), (23, 14),
                  (22, 18), (19, 21), (13, 21), (10, 19)], 3)
    icon.line([(11, 16), (15, 12), (18, 12)], 4, 2)
    icon.glyph("focus" if variant == "calibrated" else "wave", (15, 14), shade=1)
    icon.box((20, 18, 21, 19), 4)
    if variant == "signal":
        icon.line([(22, 8), (25, 8), (26, 11)], 4)


CORE_SHAPES = {
    "stable": [(5, 17), (6, 11), (10, 7), (17, 5), (25, 9), (28, 15),
               (27, 23), (21, 27), (12, 27), (7, 24)],
    "interrupt": [(4, 17), (8, 12), (9, 8), (15, 6), (23, 7), (28, 12),
                  (25, 16), (29, 19), (25, 25), (20, 27), (12, 25), (6, 23)],
    "frame": [(5, 12), (10, 7), (13, 8), (16, 4), (23, 6), (26, 12), (26, 19),
              (29, 21), (25, 27), (17, 27), (14, 24), (8, 25), (4, 21)],
    "final_key": [(3, 23), (7, 18), (11, 18), (15, 14), (15, 9), (20, 4),
                  (26, 6), (29, 11), (27, 16), (21, 19), (17, 19), (13, 25),
                  (9, 25), (7, 28), (3, 27)],
    "boss_signal": [(4, 20), (7, 13), (11, 11), (13, 5), (18, 7), (23, 5),
                    (28, 10), (28, 18), (25, 25), (22, 27), (14, 25), (7, 27)],
    "revival": [(4, 18), (7, 13), (10, 13), (10, 8), (18, 4), (23, 8),
                (23, 12), (28, 15), (28, 22), (23, 26), (16, 27), (12, 25),
                (7, 27), (4, 23)],
    "d10": [(5, 12), (9, 7), (13, 7), (16, 4), (20, 7), (24, 7), (28, 13),
            (27, 22), (23, 25), (19, 25), (16, 28), (12, 25), (8, 25), (4, 21)],
    "d20": [(3, 20), (6, 15), (8, 10), (13, 7), (18, 8), (21, 5), (27, 6),
            (28, 13), (25, 17), (29, 21), (24, 26), (17, 24), (12, 28), (6, 26)],
    "d30": [(5, 13), (10, 10), (11, 7), (17, 5), (24, 7), (26, 10), (24, 14),
            (29, 17), (28, 24), (24, 27), (17, 25), (11, 28), (6, 24), (4, 19)],
    "d40": [(4, 21), (4, 16), (9, 11), (9, 7), (14, 6), (17, 3), (21, 6),
            (25, 6), (25, 12), (28, 16), (29, 22), (22, 27), (16, 28), (9, 26)],
}


def core(icon, variant):
    icon.polygon(CORE_SHAPES[variant], 1, edge=0)
    if variant == "frame":
        icon.polygon([(7, 12), (11, 9), (15, 10), (17, 6), (22, 8), (24, 12),
                      (23, 20), (26, 22), (24, 25), (18, 25), (13, 22), (8, 23), (6, 21)], 2)
        icon.draw.polygon([(10, 14), (14, 11), (19, 10), (23, 13), (23, 19),
                           (19, 22), (13, 21), (9, 18)], fill=(0, 0, 0, 0),
                          outline=icon.ink[0])
        icon.line([(6, 12), (10, 9), (13, 10)], 4, 2)
        icon.line([(17, 6), (21, 8), (23, 9)], 4, 2)
        icon.box((7, 21, 9, 22), 3)
        icon.box((22, 23, 24, 24), 4)
        return

    if variant == "final_key":
        icon.polygon([(5, 23), (8, 20), (13, 21), (19, 14), (22, 17),
                      (17, 19), (12, 25), (8, 26), (5, 25)], 3)
        icon.line([(6, 23), (10, 22), (14, 20), (17, 17)], 4)
        icon.polygon([(16, 10), (20, 5), (25, 7), (28, 12), (25, 16),
                      (20, 18), (16, 14)], 3, edge=0)
        icon.glyph("rune", (19, 9), shade=1)
        return

    icon.polygon([(7, 16), (11, 11), (17, 8), (23, 10), (26, 15),
                  (24, 22), (20, 25), (13, 24), (8, 22)], 2)
    icon.line([(9, 15), (13, 11), (18, 9), (22, 11)], 4)
    icon.polygon([(11, 15), (16, 11), (22, 13), (24, 18), (20, 23),
                  (14, 23), (10, 20)], 1, edge=0)
    icon.polygon([(13, 16), (17, 13), (21, 14), (22, 18), (19, 21),
                  (14, 21), (12, 19)], 3)
    key = {"stable": "lock", "interrupt": "band",
           "boss_signal": "stem", "revival": "cross", "d10": "wave",
           "d20": "nodes", "d30": "shell", "d40": "crack"}[variant]
    icon.glyph(key, (14, 15), shade=4 if variant in {"boss_signal", "revival", "d10", "d40"} else 1)
    icon.box((8, 20, 9, 21), 4)
    icon.box((23, 19, 24, 20), 4)
    if variant == "d40":
        icon.line([(8, 11), (11, 8), (12, 13)], 3, 2)
        icon.line([(23, 8), (25, 10), (24, 14)], 3, 2)
    if variant in {"boss_signal", "d10"}:
        icon.box((15, 7, 17, 9), 4)


def proof(icon, variant):
    # Stamped parts form one set, each with its own enamel and notch.
    shape = {
        "d10": [(5, 16), (7, 10), (12, 8), (16, 5), (24, 7), (28, 12),
                (27, 20), (23, 24), (21, 25), (16, 28), (11, 25), (6, 23)],
        "a": [(5, 11), (11, 8), (15, 8), (15, 5), (20, 5), (20, 8), (25, 8),
              (28, 14), (27, 23), (22, 27), (16, 24), (10, 26), (5, 22)],
        "b": [(5, 14), (10, 8), (19, 6), (24, 8), (28, 13), (25, 17),
              (28, 22), (23, 27), (17, 25), (12, 27), (6, 23)],
        "c": [(5, 13), (10, 8), (17, 5), (23, 6), (27, 11), (27, 22),
              (23, 26), (18, 26), (15, 29), (11, 24), (6, 24)],
        "d": [(4, 17), (7, 12), (7, 8), (13, 6), (18, 8), (24, 6), (27, 10),
              (26, 16), (28, 21), (24, 26), (19, 26), (14, 28), (7, 25)],
    }[variant]
    icon.polygon(shape, 1, edge=0)
    icon.polygon([(7, 15), (11, 10), (20, 8), (25, 11), (25, 19),
                  (21, 24), (12, 24), (7, 21)], 2)
    icon.line([(8, 16), (12, 11), (20, 10), (23, 12)], 4, 2)
    icon.polygon([(10, 16), (15, 12), (22, 13), (24, 17),
                  (20, 22), (13, 23), (10, 20)], 1, edge=0)
    icon.glyph({"d10": "diamond", "a": "lock", "b": "leaf", "c": "cross", "d": "wave"}[variant],
               (14, 15), shade=4)


def brace(icon, variant):
    icon.polygon([(4, 15), (9, 12), (12, 13), (14, 6), (19, 5), (23, 9),
                  (24, 15), (28, 20), (27, 24), (22, 27), (18, 23), (12, 25),
                  (6, 24), (3, 20)], 1, edge=0)
    icon.polygon([(6, 15), (10, 13), (14, 16), (15, 9), (19, 7), (22, 11),
                  (22, 16), (26, 20), (25, 23), (21, 24), (17, 20), (12, 23),
                  (7, 23), (5, 20)], 2)
    icon.line([(7, 17), (10, 15), (14, 19), (17, 17), (17, 10), (19, 9)], 4, 2)
    icon.line([(17, 19), (21, 20), (23, 23)], 3, 2)
    icon.box((8, 19, 11, 22), 0)
    icon.box((9, 20, 10, 21), 4)
    if variant == "reinforced":
        icon.polygon([(11, 15), (17, 11), (23, 14), (23, 20),
                      (18, 24), (13, 22)], 3, edge=0)
        icon.glyph("cross", (14, 15), shade=1)


def ammo(icon, variant):
    stamps = {
        "arrow": [(-4, -4), (0, 0), (4, 4)],
        "purify": [(-4, -2), (0, -1), (3, 4)],
        "pierce": [(-3, -2), (3, 3)],
        "resonance": [(-4, -4), (0, 1), (4, 3)],
        "dart": [(-4, -3), (-1, -1), (2, 1), (4, 4)],
    }[variant]
    short = 2 if variant == "dart" else 0
    for sx, sy in stamps:
        heel = (8 + sx + short, 23 + sy - short)
        top_x, top_y = 23 + sx - short, 8 + sy + short
        icon.line([heel, (top_x, top_y)], 0, 4)
        icon.line([heel, (top_x, top_y)], 2, 2)
        icon.polygon([(top_x - 3, top_y + 3), (top_x - 2, top_y - 1),
                      (top_x + 2, top_y - 2), (top_x + 3, top_y + 1),
                      (top_x, top_y + 4)], 3, edge=0)
        icon.box((top_x, top_y, top_x + 1, top_y + 1), 4)
        if variant in {"purify", "arrow", "dart"}:
            x, y = heel
            icon.polygon([(x - 2, y), (x + 1, y - 3), (x + 3, y - 1),
                          (x, y + 2), (x - 2, y + 2)], 3, edge=0)
    # The rolled binding reads as a bundle even at an inventory slot's icon size.
    icon.polygon([(9, 13), (11, 11), (22, 19), (22, 22), (19, 23), (10, 16)],
                 1, edge=0)
    icon.line([(11, 13), (19, 19), (21, 19)], 4, 2)
    if variant == "resonance":
        icon.glyph("wave", (16, 5))
    if variant == "purify":
        icon.glyph("cross", (19, 10), shade=4)


def device(icon, variant):
    if variant == "stake":
        icon.polygon([(4, 24), (7, 19), (14, 15), (20, 8), (19, 5), (22, 3),
                      (28, 5), (29, 11), (26, 14), (23, 13), (16, 21),
                      (9, 27), (5, 28)], 1, edge=0)
        icon.line([(6, 24), (12, 21), (17, 17), (23, 10)], 3, 3)
        icon.line([(11, 20), (20, 13)], 4, 2)
        icon.polygon([(19, 8), (22, 5), (26, 5), (28, 8),
                      (26, 12), (22, 12)], 3, edge=0)
        icon.box((23, 7, 25, 8), 4)
        return

    shapes = {
        "charge": [(6, 15), (9, 12), (9, 8), (14, 8), (17, 5), (23, 5),
                   (27, 8), (27, 17), (29, 19), (27, 22), (21, 22),
                   (17, 28), (7, 25), (4, 21)],
        "extractor": [(3, 22), (7, 18), (11, 18), (12, 11), (17, 6),
                      (24, 6), (28, 10), (26, 15), (20, 18), (16, 18),
                      (11, 25), (6, 27)],
        "analyzer": [(4, 12), (11, 7), (15, 8), (18, 5), (22, 5),
                     (22, 8), (27, 10), (27, 23), (22, 27), (9, 26), (4, 22)],
        "purifier": [(4, 23), (7, 17), (8, 10), (12, 6), (15, 6), (15, 3),
                     (20, 3), (20, 6), (24, 8), (24, 15), (28, 17), (28, 24),
                     (23, 28), (12, 27), (8, 25), (5, 26)],
        "beacon": [(4, 22), (7, 17), (11, 16), (10, 11), (12, 7), (18, 5), (23, 8),
                   (24, 12), (23, 16), (27, 19), (28, 24), (24, 27), (10, 27), (5, 25)],
        "ledger": [(4, 14), (9, 9), (15, 10), (22, 6), (27, 8), (28, 22),
                   (23, 26), (17, 25), (12, 28), (6, 25)],
    }
    icon.polygon(shapes[variant], 1, edge=0)
    if variant == "ledger":
        icon.polygon([(6, 15), (10, 11), (17, 13), (17, 23), (12, 26), (7, 23)], 2)
        icon.polygon([(16, 12), (22, 8), (26, 9), (26, 21), (22, 24), (17, 24)], 3)
        icon.line([(8, 18), (12, 16), (15, 17)], 4)
        icon.line([(8, 21), (12, 20), (15, 21)], 4)
        icon.glyph("band", (19, 13), shade=1)
        return
    if variant == "extractor":
        icon.polygon([(7, 21), (13, 17), (14, 13), (18, 8), (24, 8),
                      (26, 10), (23, 14), (20, 16), (15, 17), (9, 23), (6, 24)], 2)
        icon.line([(15, 13), (19, 9), (23, 9)], 4, 2)
        icon.line([(8, 21), (12, 19)], 4, 2)
        icon.glyph("drop", (18, 10), shade=1)
        return
    if variant == "charge":
        icon.polygon([(6, 16), (17, 7), (23, 7), (26, 10), (26, 17),
                      (17, 26), (9, 24), (6, 21)], 2)
        icon.polygon([(7, 16), (17, 8), (22, 8), (25, 11), (16, 20), (11, 20)], 3)
        icon.line([(7, 17), (16, 10), (22, 9)], 4, 2)
        icon.line([(12, 15), (17, 21), (17, 25)], 1, 2)
        icon.glyph("bolt", (17, 13), shade=4)
        icon.box((25, 19, 27, 20), 4)
        return
    if variant == "analyzer":
        icon.polygon([(6, 13), (11, 9), (20, 9), (25, 11),
                      (25, 22), (21, 25), (9, 24), (6, 21)], 2)
        icon.polygon([(8, 14), (12, 11), (23, 12), (23, 18), (10, 19)], 0)
        icon.polygon([(9, 14), (13, 12), (22, 13), (22, 16), (10, 18)], 3)
        icon.glyph("wave", (12, 13), shade=1)
        icon.line([(10, 22), (18, 22)], 4, 2)
        icon.box((21, 21, 23, 22), 3)
        icon.box((19, 6, 21, 8), 4)
        return
    if variant == "purifier":
        icon.polygon([(8, 19), (9, 12), (13, 8), (19, 7), (23, 9),
                      (22, 18), (25, 20), (25, 24), (21, 26), (12, 25)], 2)
        icon.polygon([(11, 12), (14, 10), (20, 9), (21, 13), (20, 20),
                      (15, 23), (11, 21)], 3, edge=0)
        icon.line([(13, 12), (13, 18)], 4, 2)
        icon.line([(10, 23), (15, 24), (21, 22)], 4, 2)
        icon.glyph("drop", (15, 14), shade=1)
        icon.box((16, 4, 19, 6), 4)
        return

    icon.polygon([(11, 16), (12, 10), (17, 7), (22, 10), (23, 17)], 3, edge=0)
    icon.line([(13, 12), (16, 9), (19, 9)], 4, 2)
    icon.polygon([(6, 21), (10, 17), (22, 17), (26, 21),
                  (25, 24), (23, 26), (9, 25), (6, 24)], 2, edge=0)
    icon.line([(8, 21), (13, 19), (22, 19), (24, 20)], 4, 2)
    icon.glyph("cross", (14, 19))


# Production recipes are explicit so that the art stays stable under catalog edits.
# The last column selects the named silhouette or ornament used by its painter.
RECIPES = {
    "WSR-WOOD": (stock, "oak", "wood"),
    "WSR-STONE": (stock, "stone", "stone"),
    "WSR-FIBER": (cloth, "linen", "fiber"),
    "WSR-LEATHER": (cloth, "cedar", "leather"),
    "WSR-RATION": (pouch, "moss", "ration"),
    "WSR-COAL": (stock, "coal", "coal"),
    "WSR-IRON": (stock, "iron", "iron"),
    "WSR-COPPER": (stock, "copper", "copper"),
    "WSR-GOLD": (stock, "gold", "gold"),
    "WSR-REDSTONE": (powder, "brick", "circuit"),
    "WSR-AMETHYST": (crystal, "violet", "amethyst"),
    "WSR-MAGIC_CRYSTAL": (crystal, "sea", "magic"),
    "WSR-TISSUE": (organic, "plum", "tissue"),
    "WSR-MUTATION_SHARD": (crystal, "plum", "mutation"),
    "WSR-HERB": (herb, "moss", "leaf"),
    "WSR-ELASTIC_FIBER": (cloth, "sea", "elastic_fiber"),
    "WSR-TOXIN_SAMPLE": (vial, "toxin", "toxin"),
    "WSR-THERMAL_SAMPLE": (vial, "copper", "thermal"),
    "WSR-HEMATIC_SAMPLE": (vial, "blood", "hematic"),
    "WSR-NEURAL_SAMPLE": (vial, "signal", "neural"),
    "WSR-VITAL_TISSUE": (organic, "blood", "vital"),
    "WSR-PURIFY_CATALYST": (crystal, "purify", "catalyst"),
    "WSR-RIFT_POWDER": (powder, "violet", "rift"),
    "WSR-REFINED_MUTATION": (crystal, "plum", "refined"),
    "WSR-STABLE_CORE": (core, "sea", "stable"),
    "WSR-PURIFY_MEDIUM": (organic, "purify", "medium"),
    "WSR-HARD_AGGREGATE": (stock, "steel", "aggregate"),
    "WSR-RESONANCE_COIL": (coil, "signal", "resonance"),
    "WSR-PATTERN_RESIDUE": (powder, "steel", "pattern"),
    "WSR-HIGH_DENSITY_ALLOY": (stock, "basalt", "dense"),
    "WSR-INTERRUPT_CORE": (core, "violet", "interrupt"),
    "WSR-POWER_MATRIX": (circuit, "copper", "power"),
    "WSR-CALIBRATED_LENS": (lens, "cool", "calibrated"),
    "WSR-PURIFY_MATRIX": (circuit, "purify", "purify"),
    "WSR-STABILIZED_FRAME": (core, "steel", "frame"),
    "WSR-FINAL_SIGNAL_KEY": (core, "gold", "final_key"),
    "WSR-HARDWOOD_PART": (stock, "cedar", "hardwood"),
    "WSR-SINTERED_AGGREGATE": (stock, "basalt", "sintered"),
    "WSR-METAL_PLATE": (stock, "steel", "plate"),
    "WSR-COPPER_COIL": (coil, "copper", "raw"),
    "WSR-REFINED_ALLOY": (stock, "steel", "refined"),
    "WSR-PRECISION_PART": (circuit, "iron", "precision"),
    "WSR-CRUDE_PURIFY_CATALYST": (crystal, "toxin", "crude"),
    "WSR-SIGNAL_LENS": (lens, "signal", "signal"),
    "WSR-REINFORCED_CLOTH": (cloth, "medical", "cloth"),
    "WSR-STERILE_GEL": (organic, "cool", "gel"),
    "WSR-ELASTIC_WEAVE": (cloth, "purify", "weave"),
    "WSR-REINFORCED_ALLOY": (stock, "sea", "reinforced"),
    "WSR-NEURAL_CIRCUIT": (circuit, "signal", "neural"),
    "WSR-BIO_MEDIUM": (organic, "bio", "bio_medium"),
    "WSR-STATUS_PLATE": (circuit, "steel", "status"),
    "WSR-RESONANT_RESIDUE": (circuit, "violet", "resonance"),
    "WSR-NEURAL_RESIDUE": (circuit, "plum", "neural_residue"),
    "WSP-BOSS-D10-CORE": (proof, "signal", "d10"),
    "WSP-REBUILD-PART-A": (proof, "sea", "a"),
    "WSP-REBUILD-PART-B": (proof, "moss", "b"),
    "WSP-REBUILD-PART-C": (proof, "purify", "c"),
    "WSP-REBUILD-PART-D": (proof, "violet", "d"),
    "WSR-BOSS_SIGNAL_CORE": (core, "brick", "boss_signal"),
    "WSR-MEMORY_CRYSTAL": (crystal, "signal", "memory"),
    "WSI-CONS-RATION_PACK": (pouch, "honey", "field_ration"),
    "WSI-CONS-BANDAGE": (cloth, "medical", "bandage"),
    "WSI-CONS-REPAIR_KIT": (pouch, "steel", "repair"),
    "WSI-AMMO-ARROW_BUNDLE": (ammo, "linen", "arrow"),
    "WSI-AMMO-PIERCING_BOLT_BUNDLE": (ammo, "steel", "pierce"),
    "WSI-CONS-PURIFY_AMPOULE": (vial, "purify", "ampoule"),
    "WSI-CONS-AP_STIM": (vial, "honey", "stim"),
    "WSI-CONS-RESCUE_BRACE": (brace, "linen", "rescue"),
    "WSI-CONS-PORTABLE_PURIFIER_CHARGE": (device, "purify", "charge"),
    "WSI-CONS-ANTIDOTE_INJECTION": (vial, "sea", "antidote"),
    "WSI-CONS-COOLING_SALVE": (vial, "cool", "salve"),
    "WSI-CONS-TOURNIQUET": (cloth, "blood", "tourniquet"),
    "WSI-CONS-NEURAL_STABILIZER": (vial, "signal", "stabilizer"),
    "WSI-CONS-REINFORCED_RESCUE_BRACE": (brace, "steel", "reinforced"),
    "WSI-CONS-BIO_SHIELD_AMPOULE": (vial, "bio", "bio_ampoule"),
    "WSI-AMMO-PURIFY_ARROW_BUNDLE": (ammo, "purify", "purify"),
    "WSI-AMMO-RESONANCE_BOLT_BUNDLE": (ammo, "violet", "resonance"),
    "WSI-AMMO-STABILIZER_DART_BUNDLE": (ammo, "sea", "dart"),
    "WSI-CONS-REVIVAL_CORE": (core, "purify", "revival"),
    "WSI-PORTABLE-CRAFT_KIT": (pouch, "cedar", "craft"),
    "WSI-PORTABLE-SAMPLE_EXTRACTOR": (device, "steel", "extractor"),
    "WSI-PORTABLE-ANALYZER": (device, "signal", "analyzer"),
    "WSI-PORTABLE-PURIFIER": (device, "purify", "purifier"),
    "WSI-PORTABLE-SIGNAL_STAKE": (device, "copper", "stake"),
    "WSI-PORTABLE-RESCUE_BEACON": (device, "brick", "beacon"),
    "WSI-PORTABLE-LEDGER": (device, "cedar", "ledger"),
    "WSI-CALL-D10": (core, "sea", "d10"),
    "WSI-CALL-D20": (core, "signal", "d20"),
    "WSI-CALL-D30": (core, "moss", "d30"),
    "WSI-CALL-D40": (core, "copper", "d40"),
}

SUPPORTED_IDS = frozenset(RECIPES)


def render(item: dict) -> Image.Image:
    painter, palette, variant = RECIPES[item["id"]]
    icon = PixelIcon(palette)
    painter(icon, variant)
    return icon.image
