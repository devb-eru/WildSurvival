from typing import NamedTuple

from PIL import Image, ImageDraw


class Palette(NamedTuple):
    outline: str
    shadow: str
    base: str
    light: str
    accent: str
    glint: str


class Style(NamedTuple):
    palette: Palette
    motif: str


PALETTES = {
    "pioneer": Palette("#272333", "#555568", "#88838a", "#c9c1b0", "#b57749", "#f1ce91"),
    "forest": Palette("#1c2b2b", "#3d5052", "#687d6e", "#a9b99a", "#ba914e", "#fae1a0"),
    "bastion": Palette("#272331", "#53506e", "#797ca4", "#b8bed3", "#c17e58", "#f5dca4"),
    "flare": Palette("#2a2134", "#624352", "#a7604e", "#dfa28a", "#f2a74d", "#fff0ac"),
    "signal": Palette("#202a35", "#355468", "#4d8799", "#88c3cb", "#f2ad57", "#ffebae"),
    "rift": Palette("#221f39", "#484370", "#7b6da5", "#afa6d3", "#73e0d4", "#c8fff5"),
    "dawn": Palette("#21323b", "#4e697c", "#88acb5", "#ccdfda", "#e7a663", "#fff0b5"),
    "toxin": Palette("#222b29", "#3d5849", "#63825c", "#9ab17c", "#c8d658", "#f9eea2"),
    "split": Palette("#262539", "#4c5268", "#768696", "#b0cad0", "#9bd486", "#eff3bb"),
    "phase": Palette("#20283f", "#454f78", "#6f77ab", "#bbaed6", "#68debd", "#d1ffdf"),
    "graft": Palette("#282235", "#62415a", "#92727d", "#ceb0a8", "#e68787", "#ffcbb1"),
    "watch": Palette("#1d2b3b", "#38516d", "#507c98", "#a0b8d1", "#df9a65", "#ffe1a8"),
    "relay": Palette("#1c2736", "#3f526b", "#668d9d", "#b5dad6", "#79dbd1", "#dcfff1"),
    "purify": Palette("#242d3b", "#567083", "#8aaaba", "#caddd7", "#79d6a5", "#edffd4"),
    "counter": Palette("#272337", "#564467", "#746988", "#b99cb9", "#f4bf71", "#fff0b9"),
    "mutant": Palette("#24252e", "#535351", "#76745f", "#b29a7e", "#dbb255", "#ffdf92"),
    "break": Palette("#292334", "#504665", "#79768c", "#c2bbcd", "#ed8f70", "#ffd3a6"),
    "cinder": Palette("#332337", "#67414e", "#9d675c", "#cfaa87", "#f3a056", "#fff1b8"),
    "scout": Palette("#202c34", "#3e5861", "#627f85", "#a5b8b0", "#e4b666", "#ffe5a2"),
    "medic": Palette("#2a2a3d", "#636880", "#919bb0", "#d1dbd8", "#ef7b80", "#ffcfb7"),
    "guard": Palette("#302636", "#63495f", "#877288", "#bba7b4", "#e5be64", "#ffebaf"),
    "signalcloth": Palette("#283040", "#48547d", "#738eb2", "#b0c8de", "#f7b45b", "#fff2b9"),
    "brass": Palette("#2d2932", "#6f5748", "#a88757", "#e2c886", "#78aeb1", "#d5e6c7"),
}


def style(palette, motif):
    return Style(PALETTES[palette], motif)


def canvas(size=(32, 32)):
    image = Image.new("RGBA", size)
    return image, ImageDraw.Draw(image)


def facet(draw, body, ridge, palette):
    draw.polygon(body, fill=palette.base, outline=palette.outline)
    draw.line(ridge, fill=palette.light)


def metal_band(draw, area, palette):
    x0, y0, x1, y1 = area
    draw.rectangle(area, fill=palette.shadow, outline=palette.outline)
    draw.line((x0 + 1, y0 + 1, x1 - 1, y0 + 1), fill=palette.light)
    draw.line((x0 + 1, y1 - 1, x1 - 1, y1 - 1), fill=palette.base)


def mark(draw, center, motif, palette, scale=1):
    x, y = center

    def points(offsets):
        return [(x + dx * scale, y + dy * scale) for dx, dy in offsets]

    def path(offsets, color=palette.accent):
        draw.line(points(offsets), fill=color, width=scale)

    match motif:
        case "cross":
            path([(-3, 0), (3, 0)])
            path([(0, -3), (0, 3)], palette.glint)
        case "split":
            path([(-3, 2), (-3, -2), (-1, -2)])
            path([(3, -2), (3, 2), (1, 2)], palette.glint)
        case "chevron":
            path([(-3, -1), (0, 2), (3, -1)])
            path([(-2, -2), (0, 0), (2, -2)], palette.glint)
        case "pulse":
            path([(-3, 1), (-2, 1), (-1, -2), (1, 2), (2, -1), (3, -1)])
        case "stitch":
            path([(-2, 2), (2, -2)])
            path([(-2, 0), (0, 2)], palette.glint)
            path([(0, -2), (2, 0)], palette.glint)
        case "flame":
            draw.polygon(points([(0, -3), (1, 0), (3, 1), (1, 3), (-2, 3), (-3, 1)]), fill=palette.accent)
            path([(0, 0), (-1, 2), (0, 2)], palette.glint)
        case "spore":
            for dx, dy in [(-3, 0), (0, -2), (2, 2)]:
                draw.rectangle(
                    (x + dx * scale, y + dy * scale, x + (dx + 1) * scale - 1, y + (dy + 1) * scale - 1),
                    fill=palette.glint if dy == -2 else palette.accent,
                )
        case "bars":
            path([(-3, -2), (3, -2)])
            path([(-2, 0), (2, 0)], palette.glint)
            path([(-1, 2), (1, 2)])
        case "hook":
            path([(-2, -2), (2, -2), (2, 1), (1, 2), (-1, 2)])
            path([(0, -1), (0, 1)], palette.glint)
        case "eye":
            path([(-3, 0), (-1, -2), (1, -2), (3, 0), (1, 2), (-1, 2), (-3, 0)])
            path([(0, -1), (0, 1)], palette.glint)
        case "ring":
            path([(-2, -2), (2, -2), (2, 2), (-2, 2), (-2, -2)])
            path([(-1, 0), (1, 0)], palette.glint)
        case "diamond":
            path([(-3, 0), (0, -3), (3, 0), (0, 3), (-3, 0)])
            path([(0, -1), (0, 1)], palette.glint)
        case _:
            raise ValueError(f"Unknown gear emblem {motif!r}")
