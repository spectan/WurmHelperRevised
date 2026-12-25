# Merged mods

These client mods are built into WurmHelper. Each folder holds one mod's original source, unchanged except where noted below,
together with its license (or permission note) and `SOURCE.txt`, which records the upstream repository and the exact commit included.

| Module (`id`) | Original mod | Author | License | Console commands | What it does |
|---|---|---|---|---|---|
| UI Scale (`uiscale`) | [WurmUIScale](https://github.com/liv-on/WurmUIScale) | liv-on | MIT | `uifade` | Scales the whole interface for high-resolution screens |
| Archeology Grouping (`archeogroup`) | [archeogroup](https://github.com/bdew-wurm/archeogroup) | bdew | LGPL-3.0 | - | Groups archaeology fragments in the inventory |
| Improved Compass (`compass`) | [compass](https://github.com/bdew-wurm/compass) | bdew | LGPL-3.0 | - | Improved compass on the HUD |
| WurmEspRevisited (`esp`) | [WurmEspRevisited](https://github.com/encode32/WurmEspRevisited) | encode32 | MIT | `esp` (bare `esp` lists its subcommands) | Highlights players, creatures, items and tiles |
| EZBulk (`ezbulk`) | [wurm-EZBulk](https://github.com/RoselyndsShadow/wurm-EZBulk) | RoselyndsShadow | used with permission | `ezbulk`, `ezbulk_reload`, `ezbulk_debug`, `ezbulk_stop`, `ezbulk_cancel` | Fast bulk container transfers without the quantity dialog (CTRL/SHIFT while dragging) |
| Fish Buddy (`fishbuddy`) | [fishbuddy](https://github.com/bdew-wurm/fishbuddy) | bdew | LGPL-3.0 | - | Fishing helper window |
| FreecamMod (`freecam`) | [FreecamMod](https://github.com/Snidor/FreecamMod) | Snidor | used with permission | `togglefreecam` (then `lockcam`, `unlockcam`, `setcam`, `dumpcam`, `qscam`, `qlcam`) | Free camera |
| WUClientImprovedImprove (`improvedimprove`) | [WUClientImprovedImprove](https://github.com/munsta0/WUClientImprovedImprove) | munsta0 | used with permission | - | Improve actions use the right tool from the toolbelt |
| Live HUD Map (`livemap`) | [LiveHudMap](https://github.com/ago1024/LiveHudMap) | ago1024 | used with permission | `toggle livemap`, `livemap zoom in\|out`, `livemap view flat\|3d\|topo` | Live map window on the HUD |
| Skill Gain Tracker (`skilltrack`) | [skilltrack](https://github.com/bdew-wurm/skilltrack) | bdew | LGPL-3.0 | `toggle_gain_tracker` | Skill gain tracker window |
| Time Lock (`timelock`) | [timelock](https://github.com/bdew-wurm/timelock) | bdew | LGPL-3.0 | `timelock` | Locks the time of day shown by the client |
| Max Toolbelt (`toolbelt`) | [toolbelt](https://github.com/bdew-wurm/toolbelt) | bdew | LGPL-3.0 | - | Unlocks all toolbelt slots |
| Better Tooltips (`tooltips`) | [tooltips](https://github.com/bdew-wurm/tooltips) | bdew | LGPL-3.0 | - | Extra information in tooltips |
| Render Tweaks (`rendertweaks`) | [WurmRenderTweaks](https://github.com/TysonCodes/WurmRenderTweaks) | TysonCodes | MIT | `toggleGrass`, `toggleTrees`, `weather` | Hide grass and trees, open the weather controls |
| SkloGraphics (`sklographics`) | binary only, [modules/sklographics](sklographics/SOURCE.txt) | Sklotopolis | not recorded | - | Graphics overhaul: shadows, water, sky, trees and post-processing. Its auto-updater is off inside WurmHelper |

In the game, `modules` lists every module with its state and its commands, and `info` lists the module commands
after WurmHelper's own (`info <command>`, e.g. `info livemap`, shows a module's commands).

## Conventions

These hold for every module and for WurmHelper's own commands and settings:

- **Commands** are matched ignoring case, `-`, `_` and spaces: `toggle_gain_tracker`, `toggleGainTracker` and
  `toggle gain tracker` are the same command, as are `toggle livemap` and `toggle_livemap`, `togglegrass` and `toggle_grass`,
  `hidemount` and `hide_mount`. The spellings in the table above keep working.
- **Colours** are `R,G,B`, either as 0-255 integers (`255,128,0`) or as 0-1 decimals (`1.0,0.5,0`): any part above 1 means
  0-255, otherwise a decimal point means 0-1. A value made only of 0s and 1s (`1,0,0`) is read in the scale that setting has
  always used (0-1 for `ConsoleMsgColor`, 0-255 for the esp and live map colours), so existing files read as before.
- **Setting names**: new settings are camelCase (`colorTileFlat`, `mapSize`, `promptPosition`). A renamed setting is read under
  its new name first and under its old spelling after, so files written by older versions keep working; the file is saved
  with the new name.
- **Switches** read `true`/`false`; EZBulk's (`selective_wood`, `all_meat`...) also read `on`/`off`, `yes`/`no`, `1`/`0`.
- Settings files in `mods/WurmHelper/` are written from `default-config/` on the first start only and never overwritten,
  so a setting added later is missing from an existing file and takes its default (listed below).

## Settings added in WurmHelper

| File | Setting | Default | What it does |
|---|---|---|---|
| `esp.properties` | `colorTileFlat`, `colorTileSlope` | `86,180,233` (sky blue), `230,159,0` (orange) | `esp tilescloseby` outlines of flat and sloped tiles (were green and yellow) |
| `esp.properties` | `colorTileNotRideable` | `213,94,0` (vermillion) | `esp tilesnotrideable` outlines (was red) |
| `esp.properties` | `colorTileFlower` | `204,121,167` (reddish purple) | `esp tilesflower` outlines (was green) |
| `esp.properties` | `colorTileHighlight` | `240,228,66` (yellow) | `esp planner` tiles (was red, always opaque) |
| `esp.properties` | `tileAlpha` | `0.5` | Opacity of the close-by, not rideable and flower outlines |
| `esp.properties` | `conditionedColorsAlways`, `championColorAlways` | `false`, `true` | Were `conditionedcolorsallways`, `championmcoloralways` (still read) |
| `livemap.properties` | `mapSize` | `256` | Side of the map in pixels, 160 to 1024 |
| `livemap.properties` | `markerColor` | `255,0,0` | The dot that marks your own tile |
| `sklographics.properties` | `promptPosition` | `below-left` | Where WurmHelper puts SkloGraphics' E/R prompts: `below-left`, `below`, `below-right`, `above-left`, `above`, `above-right`, or `original` (not moved). `above` keeps SkloGraphics' rule (above the cursor, below it near the bottom of the screen) |
| `sklographics.properties` | `promptOffset` | `16` | Pixels between the cursor and the near edge of a left or right prompt |

The tile defaults and the new default player colours (`colorPlayers=86,180,233`, `colorPlayersEnemy=213,94,0`, were green and
red) come from the Okabe-Ito palette, which stays distinguishable with the common kinds of colour blindness. They apply to new
installs; an existing `esp.properties` keeps its player colours and gets the tile defaults until you set them.

## Licenses

- **MIT** (`uiscale`, `esp`, `rendertweaks`): see the `LICENSE` file in the module folder.
- **LGPL-3.0** (`archeogroup`, `compass`, `fishbuddy`, `skilltrack`, `timelock`, `toolbelt`, `tooltips`): the module source stays under the
  GNU Lesser General Public License v3; see `LICENSE-LGPL-3.0.txt` in each folder. The source is available in this repository.
- **Used with permission** (`ezbulk`, `freecam`, `improvedimprove`, `livemap`): these repositories have no license. They are included with
  the permission of their authors; all rights remain with them (see `PERMISSION.txt`).

The release zip carries all of these files under `WurmHelper/licenses/`.

## Changes made when merging

- `esp`: reads `mods/WurmHelper/esp.properties` instead of `mods/wurmesp.properties` (both at startup and on `esp reload`). Changing a setting with the `esp` console command saves the file, so settings persist across sessions.
- `esp` (update fixes): every creature and ground item is tracked (a concurrent map by id, no longer an unsynchronized list) and what is outlined is decided each frame, so `esp search`, the toggles and `esp reload` also reach things that were already there. A unit reads its hover name and colours as they are now (a creature that turns raging or champion changes colour; reloaded colours apply at once). `esp search h` no longer also matches model names (and `m` hover names). The hooks catch their own errors so a problem in ESP cannot break the client's own `initialize`, and only creatures (not boats and other mobile models) are tracked.
- `ezbulk`: reads `mods/WurmHelper/ezbulk.properties` instead of `mods/ezbulk.properties`.
- `uiscale`: its log and remembered `uifade` setting go to `mods/WurmHelper/` (the folder of the jar it is in) instead of `mods/uiscale/`.
- `rendertweaks`: the render methods the 2016 original hooked (`DecorationRenderer.renderGrass`, `WorldRender.renderCells`) no longer exist in the client, so grass is hidden at `DecorationChunk.render` and trees at `SurfaceCell.renderTrees`. The commands match the first word exactly (the original swallowed anything that started with `weather`, `toggleGrass` or `toggleTrees`) and say what they did in the console. Grass and trees come back on when the client restarts.
- `esp`, `livemap`, `skilltrack`: their windows start closed; open them from the menu (or `toggle livemap`, `toggle_gain_tracker`). The originals added the window to the screen at start, and ESP and the live map also re-opened themselves if they had been open when you quit. Where a window sits and how big it is is still remembered.
- `esp` (settings): ticking a box in the ESP window saves `mods/WurmHelper/esp.properties` like the `esp` console command does, and Flower Tiles and Rideable Tiles are saved and loaded too (`tilesflower`, `tilesclosebynotrideable`; the loader ignored the second one before). The search from `esp search` is not saved.
- `esp` (commands): `esp` alone or with a word it does not know prints its usage (the original printed "Error."), and the usage
  names `search` and `planner`. The window's Animals, Items, Flower Tiles and Rideable Tiles boxes have commands too:
  `esp animals`, `esp items`, `esp tilesflower`, `esp tilesnotrideable` (also `tilesclosebynotrideable`). `esp conditioned` reports
  "conditioned creatures" (it said "champions"). Each reply names the switch: "ESP aggro mobs changed to: true".
- `esp` (colours): the tile outline colours and their opacity are settings (`colorTile*`, `tileAlpha`), every colour also reads
  0-1 decimals, and the two misspelled settings were renamed (see the tables above).
- `livemap`: `livemap zoom in|out` and `livemap view flat|3d|topo` do what the window's buttons do; `mapSize` and `markerColor`
  settings (the map was fixed at 256 px with a red marker).
- `skilltrack`: while a row flashes after a change, its name starts with `+ ` (gain) or `- ` (loss), so the change shows without
  telling green from red. The flash colours are not configurable: the module has no settings file.
- `sklographics` (WurmHelper's patch, not the mod): the E/R prompts show the keys bound to `default_action` / `repeat_action`,
  abbreviated to fit (`Mouse4` -> `M4`, `Numpad5` -> `NUM5`, `Ctrl+Shift+Numpad5` -> `C+S+NUM5`), `?` when the action has no key,
  and always the same key when it has several (fewest modifiers, then shortest). Their place is the `promptPosition` setting.
- All modules with console commands: the commands match in any spelling (see Conventions).
- Test code (`uiscaletest`, LiveHudMap's unit tests) and build files are not included.

## Updating a module

Replace the module's `java/` (and `resources/`) folder with the new upstream source, re-apply the changes listed above,
and update the commit in `SOURCE.txt`. `default-config/` holds the settings file shipped for each module that has one.
