"""Bake the guard-cut model frames into the checked-in Java resource pack."""

import json
import math
from pathlib import Path


PACK = Path(__file__).resolve().parents[1] / "resourcepacks" / "skill-vfx"
NAMESPACE = PACK / "assets" / "wildsurvival"
TEXTURE = "wildsurvival:item/vfx/guard_cut"
SEGMENTS = 12
ARC_DEGREES = 70.0
FRAMES = [(0, 2 * frame, 1.0) for frame in range(1, 7)] + [(3, 12, 0.68), (7, 12, 0.40)]


def face(u_start, u_end, v_start=0, v_end=16):
    return {"uv": [round(u_start, 4), v_start, round(u_end, 4), v_end], "texture": "#ribbon"}


def segment(index, from_index, through_index, width_factor):
    step = ARC_DEGREES / SEGMENTS
    angle = -ARC_DEGREES / 2 + (index + 0.5) * step
    radians = math.radians(angle)
    radius = 14.3
    x = 8 + math.sin(radians) * radius
    z = 8 + math.cos(radians) * radius
    half_length = 16 * math.tan(math.radians(step / 2)) + 0.015
    half_width = 1.7 * width_factor
    half_height = 0.46 * width_factor
    count = through_index - from_index
    u_start = 16 * (index - from_index) / count
    u_end = 16 * (index + 1 - from_index) / count

    def position(values):
        return [round(value, 5) for value in values]

    return {
        "from": position((x - half_length, 8 - half_height, z - half_width)),
        "to": position((x + half_length, 8 + half_height, z + half_width)),
        "rotation": {"origin": position((x, 8, z)), "axis": "y", "angle": round(angle, 5)},
        "shade": False,
        "light_emission": 15,
        "faces": {
            "up": face(u_start, u_end, 16, 0),
            "down": face(u_start, u_end, 16, 0),
            "south": face(u_start, u_end, 3, 9),
            "north": face(u_end, u_start, 6, 12),
        },
    }


def main():
    item_dir = NAMESPACE / "items" / "vfx"
    model_dir = NAMESPACE / "models" / "item" / "vfx"
    item_dir.mkdir(parents=True, exist_ok=True)
    model_dir.mkdir(parents=True, exist_ok=True)
    for frame, (start, end, width) in enumerate(FRAMES, start=1):
        name = f"guard_cut_{frame:02d}"
        item = {"model": {"type": "minecraft:model", "model": f"wildsurvival:item/vfx/{name}"},
                "swap_animation_scale": False}
        (item_dir / f"{name}.json").write_text(json.dumps(item, indent=2) + "\n", encoding="utf-8")
        header = {"ambientocclusion": False, "gui_light": "front", "textures": {"ribbon": TEXTURE}}
        elements = [json.dumps(segment(index, start, end, width), separators=(",", ":"))
                    for index in range(start, end)]
        model = json.dumps(header, indent=2)[:-2] + ',\n  "elements": [\n'
        model += ",\n".join(f"    {element}" for element in elements) + "\n  ]\n}\n"
        (model_dir / f"{name}.json").write_text(model, encoding="utf-8")


if __name__ == "__main__":
    main()
