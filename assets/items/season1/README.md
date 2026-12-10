# WildSurvival S1 Item Assets

The [classification table](classification.md) lists all 300 catalog IDs and the surfaces each one uses. The [asset index](asset-index.json) points to the delivered atlas frames and editable Blockbench files.

| Atlas | Frame | Contents |
| --- | ---: | --- |
| [Inventory](inventory.png) | 32 × 32 | Item, kit and progress icons |
| [Armor worn](armor-worn.png) | 64 × 32 | Humanoid and humanoid leggings UV layers |
| [Shield held](shield-held.png) | 64 × 64 | Shield plate and handle UV layers |
| [Weapon states](weapon-states.png) | 32 × 32 | Bow draws and crossbow draws, arrow and firework loads |

Each frame's `rect` is `[x, y, width, height]` in pixels from the sheet's top-left corner. Crop the rectangle at its native size to extract a transparent PNG. Model paths are relative to the asset index. The placed and active models embed their material textures.

Build with Python and Pillow from the repository root.

```sh
python -B -m tools.item_assets.build
python -B -m tools.item_assets.verify
```
