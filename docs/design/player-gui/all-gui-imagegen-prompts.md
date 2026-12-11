# Season 1 GUI concept art

Both PNGs were generated with the built-in ImageGen tool. They guide the art direction for the server implementation. The runtime uses fixed-size pixel backgrounds matched to Minecraft's existing slot positions.

## Stats, equipment and settings

[Generated sheet](mockups/stats-equipment-settings.png)

References were the approved player menu concept and a vanilla 26.2 screenshot of its first implementation.

> Generate ONE original pixel-art visual design sheet for WildSurvival Season 1's “야전 장비함” Minecraft server GUI family, landscape, three distinct compact inventory panels side by side on a neutral near-black canvas. Input reference 1 is style/material/colors and original interface concept; input reference 2 is actual implementation reference for native nine-column slot grid and tactile pixel scale. Palette walnut #352820 and #795840, warm paper #E4D4AF, worn pewter #55574F and amber #E3A649. Keep crisp pixel edges, sharp 90-degree grid, matte wood and paper, simple metal corner caps. One pale strip for each real title and one for existing player inventory. Only tiny accent strokes. No decorative badges, diagrams, extra copy, captions outside the panels, holograms, ornamental flourishes, rounded cards, embossed gold, or Minecraft logo. Use a shared exact width and align top edges. Each panel shows a true nine-column grid and three matching inventory rows plus separated nine-slot hotbar along its bottom. Panel left is six chest rows, title 스탯 배분, visual scheme: centered glowing points icon in row 1, a tidy line of seven small distinct stat icons in row 2 columns 2 through 8, one additional stat in row 3 center, framed amber confirm tile in bottom chest row center. Panel center is six chest rows, title 장비, visually separable featured equipped positions and recessed shelves of available equipment; small metal seam between worn slots and storage, recognizable boots/chestplate/sword/wooden shield only, one amber accent. Panel right is three chest rows, title 설정, two readable toggle wells at row 2 columns 3 and 7, tiny door/back control at row 3 center. Render at crisp enlarged nearest-neighbor pixel-art size. Player inventory title can read 소지품 in each panel. Use only the four Korean strings given; no fake readable labels. The artwork should feel like the same implemented game family, with calm functional negative space and ample icons-to-text contrast.

## Facility, HUD and notice

[Generated sheet](mockups/facility-hud-notice.png)

References were the stats/equipment/settings sheet and the same vanilla 26.2 screenshot.

> One landscape visual direction sheet, two equal two different actual-looking original Minecraft-compatible server in-game screenshot compositions of a small original voxel field camp with a wooden bench. Both match the restrained walnut/cream/pewter/amber pixel-art UI material in reference 1. Reference 2 is the in-game layout and readability baseline. LEFT half: dim the same world behind a centered wood-and-pewter 176x222-like chest overlay with one parchment label reading “시설 작업대”. Native 9-column 6-row grid, low-contrast plain walnut for deadspace, recognizable centered facility workbench icon in first row, functional sparse slots in middle for maintenance, upgrade, work and network (small anvil, tool, compass, coil); one amber upper edge for primary work, compact danger ring for physical remove, separate lower native player inventory and one hotbar. RIGHT half: open world with no modal, original voxel forest clearing, same weathered pewter corner geometry and tiny walnut plates only around compact HUD near the upper left for numeric HP and AP with green and amber narrow fills; lower quickbar supplement understated. Show one short warm cream alert “재건 관측” centered in the lower third with a small amber dot and a thin low-contrast shadow, keep walking sightline and native hotbar unobstructed. Minimal UI coverage. Both compositions sharp scale-up pixel edges, unglossy and legible. No editorial copy, mockup labels, ornamental borders beyond the interface, exterior titles, logos, streaks or heavy outlines. Use only the Korean phrases given plus HP/AP and numerals.

## Review notes

- Retain the parchment titles, square walnut frame and amber focus line. Snap every well to the native 18-pixel slot pitch.
- Crop unused vertical space from the three-row settings panel to preserve the expected inventory height. Use the actual equipment slots and visible controls from the running game in every other panel.
- Keep persistent status gauges compact and leave the existing skill rail usable. Apply the notice palette to native title, actionbar and bossbar channels so transient text fits their gameplay timing and location.
