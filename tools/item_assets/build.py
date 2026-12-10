"""Build the Season 1 source asset atlases and editable models from the classification."""

from collections import defaultdict
import json
from math import ceil, isqrt
import os
from pathlib import Path
from tempfile import TemporaryDirectory

from PIL import Image

from tools.item_assets import facilities


ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "assets/items/season1"
SHEETS = {
    "inventory.png": (32, 32),
    "weapon-states.png": (32, 32),
    "armor-worn.png": (64, 32),
    "shield-held.png": (64, 64),
}


def load_classification():
    return json.loads((ASSETS / "classification.json").read_text(encoding="utf-8"))


def write_json(path, data):
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8", newline="\n")


def build_models(classification, output):
    model_directory = output / "models"
    model_directory.mkdir(exist_ok=True)
    models = {}
    for item in classification:
        if item["work"] == "atlas":
            continue
        item_id = item["id"]
        if "existingModel" in item:
            models[item_id] = Path(os.path.relpath(ROOT / item["existingModel"], ASSETS)).as_posix()
            if not (ASSETS / models[item_id]).is_file():
                raise FileNotFoundError(item["existingModel"])
            continue
        stem = item_id.lower()
        path = model_directory / f"{stem}.bbmodel"
        models[item_id] = path.relative_to(output).as_posix()
        write_json(path, facilities.build_model(item))
    return models


def render_surfaces(classification, output, models):
    from tools.item_assets import gear, materials

    tiles = defaultdict(list)
    for item in classification:
        item_id = item["id"]
        if item["work"] == "blockbench":
            continue
        category = item["category"]
        if category == "facility":
            path = output / models[item_id]
            icon = facilities.inventory_icon(json.loads(path.read_text(encoding="utf-8")))
        elif item_id in materials.SUPPORTED_IDS:
            icon = materials.render(item)
        else:
            icon = gear.render(item)
        tiles["inventory.png"].append((item_id, "icon", icon))

        if category == "armor":
            layer = "humanoid_leggings" if item["name"].endswith("(다리)") else "humanoid"
            tiles["armor-worn.png"].append((item_id, layer, gear.render_worn(item)))
        elif category in {"bow", "crossbow", "shield"}:
            for key, texture in gear.render_states(item).items():
                sheet = "shield-held.png" if category == "shield" else "weapon-states.png"
                tiles[sheet].append((item_id, key, texture))
    return tiles


def pack_sheet(filename, tiles, output, items):
    width, height = SHEETS[filename]
    columns = ceil(len(tiles) / max(1, isqrt(ceil(len(tiles) * width / height))))
    rows = ceil(len(tiles) / columns)
    image = Image.new("RGBA", (width * columns, height * rows))
    for index, (item_id, key, tile) in enumerate(tiles):
        if tile.mode != "RGBA" or tile.size != (width, height) or tile.getbbox() is None:
            raise ValueError(f"{item_id} has an invalid {key} texture")
        x = index % columns * width
        y = index // columns * height
        image.paste(tile, (x, y))
        frame = {"sheet": filename, "rect": [x, y, width, height]}
        if key == "icon":
            items[item_id]["icon"] = frame
        else:
            items[item_id].setdefault("textures", {})[key] = frame
    image.save(output / filename, optimize=True)
    return {"size": list(image.size), "tile": [width, height]}


def main():
    classification = load_classification()
    items = {item["id"]: {} for item in classification}
    # Prepare all of the files before replacing any delivered artifact.
    with TemporaryDirectory(prefix=".build-", dir=ASSETS) as directory:
        output = Path(directory)
        models = build_models(classification, output)
        for item_id, path in models.items():
            items[item_id]["model"] = path
        tiles = render_surfaces(classification, output, models)
        sheets = {sheet: pack_sheet(sheet, tiles[sheet], output, items) for sheet in SHEETS}
        write_json(output / "asset-index.json", {"version": 1, "sheets": sheets, "items": items})
        (ASSETS / "models").mkdir(exist_ok=True)
        for model in sorted((output / "models").glob("*.bbmodel")):
            model.replace(ASSETS / "models" / model.name)
        for sheet in sheets:
            (output / sheet).replace(ASSETS / sheet)
        (output / "asset-index.json").replace(ASSETS / "asset-index.json")
    print(f"Built {len(items)} items, {len(models)} model links and {len(sheets)} atlases.")


if __name__ == "__main__":
    main()
