"""Editable Java block models and inventory sprites for the installed kit designs."""

from base64 import b64encode
from io import BytesIO
from math import ceil, floor
from random import Random
from uuid import NAMESPACE_URL, uuid5

from PIL import Image, ImageChops, ImageDraw, ImageFilter


# Each part is named separately in Blockbench so its material or shape can be edited.
# Coordinates use the normal 16-unit Minecraft block grid.
DESIGNS = {
    "C01": (
        ("Workbench legs", (2, 0, 3, 4, 9, 5), "wood"),
        ("Workbench legs", (12, 0, 3, 14, 9, 5), "wood"),
        ("Rear frame", (2, 0, 11, 14, 9, 13), "wood"),
        ("Lower shelf", (2, 3, 4, 14, 5, 12), "iron"),
        ("Canvas tool roll", (5, 5, 6, 11, 8, 10), "canvas"),
        ("Riveted worktop", (1, 9, 2, 15, 12, 14), "wood"),
        ("Measuring mat", (4, 12, 4, 12, 12.5, 10), "grid"),
        ("Clamp", (10, 11, 10, 14, 14, 13), "copper"),
    ),
    "C02": (
        ("Stone hearth", (2, 0, 2, 14, 3, 14), "stone"),
        ("Rear firebox", (3, 3, 3, 13, 10, 8), "stone"),
        ("Firebox cheek", (3, 3, 8, 6, 10, 13), "iron"),
        ("Firebox cheek", (10, 3, 8, 13, 10, 13), "iron"),
        ("Ember bed", (6, 3, 8, 10, 5, 12), "ember"),
        ("Hood", (2.5, 10, 2.5, 13.5, 12, 13.5), "iron"),
        ("Flue", (6, 12, 4, 10, 16, 8), "iron"),
        ("Flue cap", (5.5, 15, 3.5, 10.5, 16, 8.5), "copper"),
    ),
    "C03": (
        ("Skids", (2, 0, 4, 14, 2, 6), "dark"),
        ("Skids", (2, 0, 10, 14, 2, 12), "dark"),
        ("Slatted body", (2, 2, 3, 14, 10, 13), "wood"),
        ("Canvas lid", (1, 10, 2, 15, 12, 14), "canvas"),
        ("Left band", (3, 3, 13, 5, 11, 13.5), "iron"),
        ("Right band", (11, 3, 13, 13, 11, 13.5), "iron"),
        ("Latch", (7, 7, 13, 9, 11, 14), "copper"),
    ),
    "C04": (
        ("Ground cloth", (1, 0, 2, 15, 0.5, 14), "canvas"),
        ("Piped mat", (3, 0.5, 3, 11, 2, 13), "redcloth"),
        ("Rolled blanket", (3, 2, 3, 11, 4, 6), "canvas"),
        ("Marker base", (12, 0.5, 10, 15, 2, 13), "wood"),
        ("Lantern", (12.5, 2, 10.5, 14.5, 5.5, 12.5), "amber"),
        ("Lantern cap", (12, 5.5, 10, 15, 6.3, 13), "iron"),
    ),
    "C05": (
        ("Left post", (3, 0, 6, 5, 14, 10), "wood"),
        ("Right post", (11, 0, 6, 13, 14, 10), "wood"),
        ("Crossbar", (2, 13, 5, 14, 15, 11), "wood"),
        ("Hanger", (7, 10, 7, 9, 13, 9), "iron"),
        ("Bell crown", (6, 7, 6, 10, 10, 10), "copper"),
        ("Bell skirt", (5, 5, 5, 11, 7, 11), "amber"),
        ("Clapper", (7, 4, 7, 9, 5, 9), "iron"),
    ),
    "C06": (
        ("Field stove", (2, 0, 4, 14, 5, 12), "iron"),
        ("Heat grille", (5, 1, 12, 11, 4, 12.5), "ember"),
        ("Working slab", (1, 5, 3, 15, 7, 13), "wood"),
        ("Bottle stand", (5, 7, 5, 7, 14, 7), "iron"),
        ("Bottle clamp", (4, 11, 6, 12, 12, 7), "copper"),
        ("Tall reagent", (8, 7, 7, 11, 12, 10), "mint"),
        ("Field bottle", (4, 7, 9, 7, 10, 12), "amber"),
    ),
    "C07": (
        ("Tool bin", (2, 1, 2, 14, 9, 11), "wood"),
        ("Foot", (3, 0, 3, 5, 1, 11), "iron"),
        ("Foot", (11, 0, 3, 13, 1, 11), "iron"),
        ("Feather rack", (2, 9, 2, 14, 12, 5), "canvas"),
        ("Shaft groove", (5, 9, 7, 11, 9.5, 10), "iron"),
        ("Shaft bundle", (2, 9.5, 7, 13, 10.5, 8), "wood"),
        ("Shaft bundle", (3, 9.5, 9, 14, 10.5, 10), "wood"),
        ("Fastener", (7, 5, 11, 9, 8, 12), "copper"),
    ),
    "C08": (
        ("Ground beam", (1, 0, 6, 15, 2, 10), "wood"),
        ("Wide cheek", (1, 2, 4, 4, 13, 12), "wood"),
        ("Wide cheek", (12, 2, 4, 15, 13, 12), "wood"),
        ("Cross brace", (2, 4, 8, 14, 6, 11), "iron"),
        ("Warning brace", (2, 8, 8, 14, 10, 11), "hazard"),
        ("Bar", (5, 2, 7, 6, 14, 9), "iron"),
        ("Bar", (8, 2, 7, 9, 14, 9), "iron"),
        ("Bar", (10, 2, 7, 11, 14, 9), "iron"),
    ),
    "S01": (
        ("Heavy base", (1, 0, 3, 15, 3, 14), "dark"),
        ("Tool drawers", (2, 3, 4, 13, 9, 13), "iron"),
        ("Drawer pulls", (5, 5, 13, 10, 7, 13.8), "copper"),
        ("Machined bed", (1, 9, 3, 15, 11, 14), "copper"),
        ("Gridded plate", (3, 11, 6, 12, 11.5, 12), "grid"),
        ("Gauge upright", (11, 11, 4, 13, 15, 7), "iron"),
        ("Depth gauge", (9, 13, 4, 13, 15, 8), "amber"),
    ),
    "S02": (
        ("Forge base", (1, 0, 3, 15, 3, 13), "stone"),
        ("Heated pedestal", (3, 3, 4, 13, 6, 12), "iron"),
        ("Heat vent", (5, 3, 12, 11, 5, 12.5), "ember"),
        ("Anvil waist", (6, 6, 6, 10, 9, 10), "dark"),
        ("Anvil shoulder", (3, 9, 5, 12, 12, 11), "iron"),
        ("Anvil horn", (12, 9.5, 6.5, 15, 11.5, 9.5), "iron"),
        ("Forging insert", (5, 12, 6, 9, 12.7, 10), "ember"),
    ),
    "S03": (
        ("Tuning platform", (1, 0, 2, 15, 3, 14), "stone"),
        ("Wheel yoke", (2, 3, 5, 5, 11, 11), "iron"),
        ("Wheel yoke", (11, 3, 5, 14, 11, 11), "iron"),
        ("Axle", (4, 8, 7, 12, 10, 9), "copper"),
        ("Wheel middle", (6, 5, 4, 10, 13, 12), "violet"),
        ("Wheel shoulders", (6, 4, 6, 10, 14, 10), "violet"),
        ("Contact tool", (11, 10, 10, 15, 12, 12), "amber"),
    ),
    "S04": (
        ("Scrap hopper", (3, 0, 4, 13, 4, 12), "dark"),
        ("Cutting deck", (1, 4, 2, 15, 7, 14), "iron"),
        ("Carriage rail", (2, 7, 3, 5, 9, 13), "copper"),
        ("Carriage rail", (11, 7, 3, 14, 9, 13), "copper"),
        ("Cutter teeth", (7, 7, 4, 9, 10.5, 13), "iron"),
        ("Cutter crown", (7, 10.5, 6, 9, 13, 11), "iron"),
        ("Hopper release", (5, 2, 12, 11, 4, 14), "hazard"),
    ),
    "S05": (
        ("Press plinth", (1, 0, 3, 15, 3, 14), "dark"),
        ("Press column", (2, 3, 4, 5, 14, 8), "iron"),
        ("Press column", (11, 3, 4, 14, 14, 8), "iron"),
        ("Press head", (2, 12, 3, 14, 15, 9), "hazard"),
        ("Piston", (7, 8, 5, 9, 12, 8), "iron"),
        ("Compression die", (5, 6, 4, 11, 8, 10), "copper"),
        ("Feed tray", (4, 3, 7, 12, 5, 14), "grid"),
    ),
    "S06": (
        ("Terminal pedestal", (4, 0, 4, 12, 3, 12), "dark"),
        ("Cable spine", (6, 3, 4, 10, 12, 7), "copper"),
        ("Archive shelves", (2, 3, 7, 6, 8, 11), "wood"),
        ("Open console", (2, 8, 4, 14, 11, 13), "grid"),
        ("Terminal bezel", (3, 11, 4, 13, 15, 6), "iron"),
        ("Terminal screen", (4, 12, 6, 12, 14, 6.5), "cyan"),
        ("Pointer keys", (8, 11, 10, 12, 11.6, 12), "amber"),
    ),
    "S07": (
        ("Array pedestal", (3, 0, 3, 13, 2, 13), "stone"),
        ("Tripod", (2, 2, 3, 5, 7, 6), "iron"),
        ("Tripod", (11, 2, 3, 14, 7, 6), "iron"),
        ("Tripod", (7, 2, 10, 10, 7, 13), "iron"),
        ("Swivel", (5, 7, 5, 11, 9, 11), "copper"),
        ("Scope barrel", (6, 9, 2, 10, 13, 14), "copper"),
        ("Aperture housing", (5, 8.5, 11, 11, 13.5, 15), "iron"),
        ("Objective", (6, 9.5, 15, 10, 12.5, 15.5), "cyan"),
    ),
    "S08": (
        ("Recorder feet", (2, 0, 3, 14, 2, 13), "dark"),
        ("Archive case", (2, 2, 2, 14, 10, 14), "wood"),
        ("Meter frame", (4, 4, 14, 12, 8, 14.5), "iron"),
        ("Signal meter", (5, 5, 14.5, 11, 7, 15), "violet"),
        ("Turntable", (3, 10, 3, 13, 11, 12), "grid"),
        ("Recording disc", (5, 11, 4, 11, 11.4, 10), "dark"),
        ("Needle arm", (10, 11.4, 7, 13, 12.6, 9), "copper"),
    ),
    "S09": (
        ("Carved plinth", (1, 0, 1, 15, 3, 15), "stone"),
        ("Resonator body", (4, 3, 4, 12, 8, 12), "dark"),
        ("Tuned rim", (2, 8, 2, 14, 9, 14), "copper"),
        ("First prism", (3, 9, 3, 6, 12, 6), "violet"),
        ("Second prism", (10, 9, 10, 13, 12, 13), "violet"),
        ("Central prism", (6, 9, 6, 10, 14, 10), "violet"),
        ("Central prism tip", (7, 14, 7, 9, 16, 9), "iridescent"),
    ),
    "S10": (
        ("Dummy footing", (3, 0, 3, 13, 2, 13), "stone"),
        ("Stand", (7, 2, 6, 9, 15, 8), "wood"),
        ("Manipulable arms", (2, 9, 6, 14, 11, 8), "wood"),
        ("Target frame", (3, 5, 8, 13, 15, 10), "iron"),
        ("Ring scoring board", (4, 6, 10, 12, 14, 11), "target"),
        ("Head guard", (6, 14, 6, 10, 16, 9), "canvas"),
    ),
    "S11": (
        ("Cot foot frame", (1, 0, 3, 12, 2, 5), "iron"),
        ("Cot head frame", (1, 0, 11, 12, 2, 13), "iron"),
        ("Cot", (1, 2, 2, 12, 4, 14), "redcloth"),
        ("Pillow", (2, 4, 10, 11, 5.5, 13), "canvas"),
        ("Medical case", (2, 4, 4, 6, 7, 8), "medical"),
        ("Supply table", (12, 0, 8, 15, 7, 14), "iron"),
        ("Infusion stand", (13, 7, 12, 14, 14, 13), "iron"),
        ("Infusion bag", (12, 10, 9, 15, 14, 11), "mint"),
    ),
    "S12": (
        ("Recovery altar", (1, 0, 2, 15, 3, 14), "stone"),
        ("Recovery casket", (2, 3, 4, 12, 8, 12), "dark"),
        ("Casket bands", (4, 3, 12, 6, 8, 12.5), "copper"),
        ("Casket bands", (8, 3, 12, 10, 8, 12.5), "copper"),
        ("Return seal", (5, 8, 6, 9, 8.5, 10), "cyan"),
        ("Soul flame bowl", (11, 8, 4, 15, 10, 8), "iron"),
        ("Soul flame", (12, 10, 5, 14, 14, 7), "cyan"),
    ),
    "S13": (
        ("Purifier foot", (2, 0, 2, 14, 3, 14), "stone"),
        ("Filter housing", (4, 3, 4, 12, 7, 12), "grid"),
        ("Left isolator", (3, 7, 3, 6, 13, 6), "iron"),
        ("Right isolator", (10, 7, 10, 13, 13, 13), "iron"),
        ("Purification prism", (6, 7, 6, 10, 14, 10), "mint"),
        ("Purification tip", (7, 14, 7, 9, 16, 9), "cyan"),
        ("Filter inlet", (5, 4, 12, 11, 6, 13), "mint"),
    ),
    "S14": (
        ("Stake shoe", (4, 0, 4, 12, 2, 12), "stone"),
        ("Relay pylon", (7, 2, 7, 9, 13, 9), "iron"),
        ("Low induction collar", (5, 4, 5, 11, 6, 11), "copper"),
        ("Upper induction collar", (5, 9, 5, 11, 11, 11), "copper"),
        ("Antenna crosspiece", (3, 12, 7, 13, 13, 9), "cyan"),
        ("Relay capsule", (6, 13, 6, 10, 16, 10), "mint"),
    ),
    "S15": (
        ("Insulated box", (2, 0, 2, 14, 9, 14), "copper"),
        ("Shielding lid", (1, 9, 1, 15, 11, 15), "iron"),
        ("Grille frame", (3, 2, 14, 13, 8, 15), "grid"),
        ("Left baffle", (2, 4, 3, 3, 12, 6), "iron"),
        ("Right baffle", (13, 4, 3, 14, 12, 6), "iron"),
        ("Shield status", (5, 11, 5, 11, 12, 11), "mint"),
    ),
    "S16": (
        ("Pallet runners", (1, 0, 3, 15, 2, 5), "wood"),
        ("Pallet runners", (1, 0, 11, 15, 2, 13), "wood"),
        ("Lockbox", (1, 2, 2, 13, 8, 13), "iron"),
        ("Lockbox lid", (1, 8, 2, 13, 9.5, 13), "dark"),
        ("Logistics lock", (6, 6, 13, 9, 9, 14), "mint"),
        ("Stacked parcel", (2, 9.5, 3, 7, 14, 9), "canvas"),
        ("Stacked parcel", (8, 9.5, 3, 14, 12, 10), "wood"),
        ("Parcel strap", (3, 13, 3, 5, 14.5, 9), "copper"),
    ),
    "S17": (
        ("Bus base", (1, 0, 2, 15, 3, 14), "iron"),
        ("Copper manifold", (2, 3, 4, 14, 8, 12), "copper"),
        ("Power fuse 1", (3, 8, 5, 5, 13, 11), "ember"),
        ("Power fuse 2", (7, 8, 5, 9, 14, 11), "amber"),
        ("Power fuse 3", (11, 8, 5, 13, 13, 11), "ember"),
        ("Output contact", (5, 4, 12, 11, 7, 14), "dark"),
    ),
    "S18": (
        ("Magnetic footing", (1, 0, 1, 15, 2, 15), "stone"),
        ("Anchor core", (4, 2, 4, 12, 6, 12), "grid"),
        ("Compass dial", (3, 6, 3, 13, 7, 13), "dial"),
        ("North marker", (7, 7, 2, 9, 10, 4), "amber"),
        ("Side gate", (2, 7, 6, 4, 13, 10), "iron"),
        ("Side gate", (12, 7, 6, 14, 13, 10), "iron"),
        ("Waypoint bead", (7, 8, 7, 9, 10, 9), "cyan"),
    ),
    "S19": (
        ("Dispatch base", (2, 0, 3, 14, 3, 13), "stone"),
        ("Dispatch upright", (3, 3, 5, 7, 12, 10), "wood"),
        ("Dispatch lectern", (2, 8, 8, 11, 10, 14), "wood"),
        ("Message sheet", (3, 10, 9, 10, 10.5, 13), "canvas"),
        ("Cantilever", (5, 12, 4, 14, 14, 7), "iron"),
        ("Relay bell", (10, 8, 4, 14, 12, 8), "copper"),
        ("Relay socket", (9, 6, 3, 15, 8, 9), "violet"),
    ),
    "S20": (
        ("Sensor plinth", (2, 0, 2, 14, 3, 14), "dark"),
        ("Sensor chamber", (3, 3, 3, 13, 8, 13), "sensor"),
        ("Tuned horn", (3, 8, 3, 6, 12, 6), "cyan"),
        ("Tuned horn", (10, 8, 3, 13, 14, 6), "cyan"),
        ("Tuned horn", (3, 8, 10, 6, 14, 13), "cyan"),
        ("Tuned horn", (10, 8, 10, 13, 12, 13), "cyan"),
        ("Listen core", (6, 8, 6, 10, 10, 10), "violet"),
    ),
    "D01": (
        ("Mounting base", (1, 0, 6, 15, 2, 10), "stone"),
        ("Anchor post", (1, 2, 5, 4, 15, 11), "iron"),
        ("Anchor post", (12, 2, 5, 15, 15, 11), "iron"),
        ("Lower crossbeam", (3, 3, 6, 13, 5, 10), "dark"),
        ("Upper crossbeam", (3, 10, 6, 13, 12, 10), "hazard"),
        ("Wall brace", (6, 5, 7, 10, 10, 9), "iron"),
        ("Permit plate", (6, 7, 9, 10, 10, 10.5), "copper"),
    ),
    "D02": (
        ("Plate rack", (1, 0, 2, 15, 2, 14), "dark"),
        ("Cushioned tread", (3, 2, 4, 13, 2.8, 12), "grid"),
        ("Left check arm", (2, 3, 3, 4, 7, 6), "iron"),
        ("Left check tip", (4, 5, 4, 7, 7, 6), "mint"),
        ("Right check arm", (12, 3, 10, 14, 7, 13), "iron"),
        ("Right check tip", (9, 5, 10, 12, 7, 12), "mint"),
        ("Warning edge", (3, 2, 13, 13, 2.8, 14), "hazard"),
    ),
    "D03": (
        ("Pressure pan", (1, 0, 1, 15, 2, 15), "dark"),
        ("Recessed bed", (3, 2, 3, 13, 4, 13), "hazard"),
        ("Impact riser", (5, 4, 5, 11, 8, 11), "iron"),
        ("Impact plate", (3, 8, 3, 13, 10, 13), "copper"),
        ("Top chevrons", (5, 10, 5, 11, 10.5, 11), "hazard"),
    ),
    "D04": (
        ("Lure base", (3, 0, 3, 13, 3, 13), "dark"),
        ("Signal shaft", (7, 3, 7, 9, 11, 9), "iron"),
        ("Suspended emitter", (5, 9, 5, 11, 13, 11), "ember"),
        ("Left vane", (2, 10, 5, 5, 15, 8), "copper"),
        ("Right vane", (11, 10, 8, 14, 15, 11), "copper"),
        ("Signal cap", (6, 13, 6, 10, 15, 10), "amber"),
    ),
    "P05": (
        ("Portable base clasp", (4, 0, 4, 12, 2, 12), "iron"),
        ("Filter capsule", (5, 2, 5, 11, 6, 11), "grid"),
        ("Ivory purifier rod", (7, 6, 7, 9, 13, 9), "canvas"),
        ("Filter lock", (6, 6, 6, 10, 7.5, 10), "copper"),
        ("Active purifier cap", (6, 13, 6, 10, 15, 10), "mint"),
    ),
    "P06": (
        ("Stake tip", (7, 0, 7, 9, 2, 9), "dark"),
        ("Wide stake shoe", (5, 2, 5, 11, 4, 11), "iron"),
        ("Copper measurement mast", (7, 4, 7, 9, 12, 9), "copper"),
        ("Transmitter fin", (3, 8, 7, 7, 11, 9), "iron"),
        ("Transmitter head", (5, 12, 5, 11, 14, 11), "amber"),
        ("Range contact", (7, 14, 7, 9, 16, 9), "cyan"),
    ),
}


# Dark seam, shadow, local color and edge highlight for each 16-pixel swatch.
MATERIALS = {
    "wood": ("392c2b", "654238", "916145", "c39261"),
    "iron": ("292932", "47464f", "6d7079", "aeb0af"),
    "dark": ("20222a", "303441", "464a55", "6c7177"),
    "copper": ("58382d", "82503b", "b5754e", "ecad71"),
    "stone": ("332e3b", "4d4552", "6b6069", "95848b"),
    "canvas": ("6d543c", "9e805b", "c7aa77", "f2d6a0"),
    "redcloth": ("4c2c3d", "78394d", "a34b56", "d97871"),
    "grid": ("24343b", "394b4e", "586e69", "99af97"),
    "hazard": ("372c34", "664242", "b47a49", "efb363"),
    "amber": ("613a35", "a4603b", "df9f58", "ffdb8b"),
    "ember": ("50283c", "963c45", "dd6641", "ffc05e"),
    "mint": ("244640", "357564", "62ac89", "b5e4ad"),
    "cyan": ("253f58", "376582", "5aabd0", "acf0e9"),
    "violet": ("33283f", "614477", "8f67aa", "ceb0e1"),
    "iridescent": ("34344d", "756291", "a893cc", "ffe1da"),
    "medical": ("613840", "a56b62", "e1c0a2", "ffeac5"),
    "target": ("4e303b", "793e51", "c8705d", "f4ce95"),
    "dial": ("2d393c", "396169", "73a290", "e5d88c"),
    "sensor": ("22313e", "2d4854", "42616c", "568783"),
}

TILE = 16
SWATCH_SHEET_SIZE = 128


def swatch(name, offset):
    seam, shadow, base, light = (f"#{color}" for color in MATERIALS[name])
    tile = Image.new("RGBA", (TILE, TILE), base)
    draw = ImageDraw.Draw(tile)
    rng = Random(1470 + offset)
    for _ in range(29):
        x, y = rng.randrange(1, 15), rng.randrange(1, 15)
        draw.line((x, y, min(14, x + rng.randrange(1, 4)), y), fill=rng.choice((shadow, light)))
    if name in {"wood", "canvas", "redcloth"}:
        for y in (4, 10):
            draw.line((1, y, 14, y), fill=shadow)
            draw.line((3, y + 1, 13, y + 1), fill=light)
    elif name == "grid":
        for x in (4, 8, 12):
            draw.line((x, 3, x, 12), fill=shadow)
            draw.line((3, x, 12, x), fill=shadow)
    elif name == "hazard":
        for y in range(2, 14):
            for x in range(2, 14):
                draw.point((x, y), fill=light if (x + y) % 7 < 3 else shadow)
    elif name in {"ember", "violet", "iridescent", "mint", "cyan", "amber"}:
        draw.polygon(((8, 1), (12, 5), (11, 10), (7, 14), (3, 10), (4, 5)), fill=shadow)
        draw.polygon(((7, 2), (9, 3), (9, 11), (7, 13), (6, 9)), fill=light)
        draw.line((5, 5, 5, 9), fill=base)
    elif name == "medical":
        draw.rectangle((3, 3, 12, 12), fill=light)
        draw.rectangle((7, 4, 8, 11), fill=seam)
        draw.rectangle((4, 7, 11, 8), fill=seam)
    elif name == "target":
        draw.rectangle((2, 2, 13, 13), fill=light)
        draw.rectangle((4, 4, 11, 11), fill=shadow)
        draw.rectangle((6, 6, 9, 9), fill=base)
        draw.rectangle((7, 7, 8, 8), fill=light)
    elif name == "dial":
        draw.polygon(((7, 2), (11, 8), (8, 8), (8, 13), (4, 8)), fill=light)
        draw.line((3, 4, 3, 11), fill=shadow)
        draw.line((12, 4, 12, 11), fill=shadow)
    elif name == "sensor":
        draw.line(((2, 9), (4, 9), (6, 5), (8, 11), (11, 7), (13, 7)), fill=light)
    else:
        draw.line((3, 3, 12, 3), fill=shadow)
        draw.line((3, 12, 12, 12), fill=shadow)
        for point in ((2, 2), (13, 2), (2, 13), (13, 13)):
            draw.point(point, fill=light)
    draw.line(((0, 15), (0, 0), (15, 0)), fill=light)
    draw.line(((0, 15), (15, 15), (15, 0)), fill=seam)
    return tile


SWATCHES = {name: swatch(name, index) for index, name in enumerate(MATERIALS)}
FACES = ("north", "east", "south", "west", "up", "down")


def uuid(item_id, part):
    return str(uuid5(NAMESPACE_URL, f"wildsurvival:season1:{item_id}/{part}"))


def design_for(item):
    if item["category"] == "facility":
        return DESIGNS[item["id"].split("-")[2]]
    return DESIGNS[{"WSI-PORTABLE-PURIFIER": "P05", "WSI-PORTABLE-SIGNAL_STAKE": "P06"}[item["id"]]]


def build_model(item):
    item_id = item["id"]
    stem = item_id.lower()
    pieces = design_for(item)
    materials = list(dict.fromkeys(material for _, _, material in pieces))
    tile_map = {}
    pixels = Image.new("RGBA", (SWATCH_SHEET_SIZE, SWATCH_SHEET_SIZE))
    for index, name in enumerate(materials):
        columns = SWATCH_SHEET_SIZE // TILE
        x, y = index % columns * TILE, index // columns * TILE
        pixels.paste(SWATCHES[name], (x, y))
        tile_map[name] = (x, y)

    elements = []
    for index, (name, bounds, material) in enumerate(pieces):
        x, y = tile_map[material]
        dimensions = [b - a for a, b in zip(bounds[:3], bounds[3:])]
        width, height, depth = (min(TILE, max(2, ceil(delta))) for delta in dimensions)
        face_dimensions = ((width, height), (depth, height), (width, height),
                           (depth, height), (width, depth), (width, depth))
        faces = {}
        for face, (w, h) in zip(FACES, face_dimensions):
            # Sample toward the tile center on small hardware, preserving the material motif.
            u, v = x + (TILE - w) // 2, y + (TILE - h) // 2
            faces[face] = {"uv": [u, v, u + w, v + h], "texture": 0}
        elements.append({
            "name": name, "from": bounds[:3], "to": bounds[3:], "origin": [8, 8, 8],
            "box_uv": False, "faces": faces, "type": "cube", "uuid": uuid(item_id, index),
        })

    buffer = BytesIO()
    pixels.save(buffer, format="PNG", optimize=True)
    texture = {
        "name": f"{stem}-materials.png", "id": "0", "uuid": uuid(item_id, "texture"),
        "width": SWATCH_SHEET_SIZE, "height": SWATCH_SHEET_SIZE,
        "uv_width": SWATCH_SHEET_SIZE, "uv_height": SWATCH_SHEET_SIZE,
        "internal": True, "visible": True, "file_format": "png",
        "source": "data:image/png;base64," + b64encode(buffer.getvalue()).decode("ascii"),
    }
    return {
        "meta": {"format_version": "5.0", "model_format": "java_block", "box_uv": False},
        "name": stem, "java_block_version": "26.3", "ambientocclusion": True,
        "front_gui_light": False, "resolution": {"width": SWATCH_SHEET_SIZE, "height": SWATCH_SHEET_SIZE},
        "elements": elements, "outliner": [element["uuid"] for element in elements],
        "textures": [texture],
    }


def projection(point):
    x, y, z = point
    return (0.86 * (x - z), 0.42 * (x + z) - y, x + 0.84 * y + z)


def inventory_icon(model):
    """Draw a nearest-neighbor isometric sprite from the same faces and UVs as the model."""
    from base64 import b64decode

    texture = Image.open(BytesIO(b64decode(model["textures"][0]["source"].split(",", 1)[1])))
    visible = []
    for part in model["elements"]:
        x, y, z = part["from"]
        a, b, c = part["to"]
        for face, corners, light in (
            ("east", ((a, b, c), (a, b, z), (a, y, c)), 0.78),
            ("south", ((x, b, c), (a, b, c), (x, y, c)), 0.93),
            ("up", ((x, b, z), (a, b, z), (x, b, c)), 1.10),
        ):
            origin, right, down = map(projection, corners)
            end = tuple(r + d - o for o, r, d in zip(origin, right, down))
            visible.append(((origin, right, down, end), part["faces"][face]["uv"], light))
    vertices = [p for polygon, _, _ in visible for p in polygon]
    min_x, min_y = (min(p[i] for p in vertices) for i in range(2))
    max_x, max_y = (max(p[i] for p in vertices) for i in range(2))
    scale = min(25 / (max_x - min_x), 25 / (max_y - min_y))
    offset_x = 16 - scale * (min_x + max_x) / 2
    offset_y = 16 - scale * (min_y + max_y) / 2
    art = Image.new("RGBA", (32, 32))
    depths = [[float("-inf")] * 32 for _ in range(32)]
    for polygon, (u0, v0, u1, v1), light in visible:
        corners = [(x * scale + offset_x, y * scale + offset_y, z) for x, y, z in polygon]
        origin, right, down, _ = corners
        ax, ay, az = (r - o for r, o in zip(right, origin))
        bx, by, bz = (d - o for d, o in zip(down, origin))
        determinant = ax * by - ay * bx
        for j in range(max(0, floor(min(p[1] for p in corners))), min(32, ceil(max(p[1] for p in corners)))):
            for i in range(max(0, floor(min(p[0] for p in corners))), min(32, ceil(max(p[0] for p in corners)))):
                px, py = i + 0.5 - origin[0], j + 0.5 - origin[1]
                s, t = (px * by - py * bx) / determinant, (ax * py - ay * px) / determinant
                if not (0 <= s < 1 and 0 <= t < 1):
                    continue
                depth = origin[2] + s * az + t * bz
                if depth <= depths[j][i]:
                    continue
                r, g, b, alpha = texture.getpixel((int(u0 + s * (u1 - u0)), int(v0 + t * (v1 - v0))))
                art.putpixel((i, j), tuple(min(255, round(v * light)) for v in (r, g, b)) + (alpha,))
                depths[j][i] = depth
    silhouette = art.getchannel("A")
    outline = silhouette.filter(ImageFilter.MaxFilter(3))
    cross = ImageChops.darker(outline, ImageChops.add(
        ImageChops.add(ImageChops.offset(silhouette, 1, 0), ImageChops.offset(silhouette, -1, 0)),
        ImageChops.add(ImageChops.offset(silhouette, 0, 1), ImageChops.offset(silhouette, 0, -1)),
    ))
    sprite = Image.new("RGBA", art.size, "#272131")
    sprite.putalpha(cross)
    sprite.alpha_composite(art)
    return sprite
