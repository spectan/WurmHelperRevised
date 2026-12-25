# Commands

Generated from the sources by `tools/gen_commands.py` - don't edit by hand.

Use `bot <bot> <key> [arguments]`. A bot is named by its abbreviation or full name, and a key by its
short name or full name (`bot tc s 0.9` = `bot tree cutter stamina 0.9`), or by an alias listed next to it
(old names stay as aliases, so existing keybinds keep working). Keys can be set before the bot is turned on.
`bot <bot> info <key>` shows a key's usage and, for timeout, stamina and clicks, its current value;
`bot <bot> status` shows all current settings. See the README for the general usage.

Short keys that mean the same in every bot that has them: `s` stamina, `c` clicks, `r` repair, `st` set target,
`tool` tool, `area` area mode, `a`/`clear` add/clear items, `at`/`ct` add/clear targets. A few older keys differ
(their descriptions say so and give an alias). Durations (timeouts, delays) take milliseconds, or 30s / 25m / 1h.

## Keys every bot has

| Key | Name | Description |
|---|---|---|
| `info <key>` | Info | Show a key's usage, description and, for timeout, stamina and clicks, its current value |
| `off` | Off | Deactivate the bot |
| `pause` | Pause | Pause/resume the bot |
| `status` | Status | Show the bot's current settings |
| `t <milliseconds>` | Timeout | Set how long the bot waits after each iteration/update (at least 100 ms). A plain number is milliseconds; 30s, 25m or 1h also work. |
| `on` | On | Start the bot (`on <key> [arguments]` sets a key first) |

## Bots

| Bot | Abbreviation | Description |
|---|---|---|
| [Archeo](#archeo) | `ac` | Investigates tiles and identifies fragments |
| [Archer](#archer) | `ar` | Automatically shoots at selected target with currently equipped bow. When the string breaks tries to place a new one. Deactivates on target death. |
| [Assistant](#assistant) | `a` | Assists player in various ways |
| [Bulk Item Getter](#bulk-item-getter) | `big` | Automatically transfers items to player's inventory from configured bulk storages. The n-th  source item will be transferred to the n-th target item |
| [Container Item Getter](#container-item-getter) | `cig` | Retrieves items from containers |
| [Crafter](#crafter) | `c` | Automatically does crafting operations using items from crafting window. New crafting operations are not starting until an action queue becomes empty. This behaviour can be disabled.  |
| [Digger](#digger) | `d` | Does the dirty job |
| [Farmer](#farmer) | `f` | Tends the fields, plants the seeds, cultivates the ground, collects harvests |
| [Flower Planter](#flower-planter) | `fp` | Skills up player's gardening skill by planting and picking flowers in surrounding area |
| [Forage Stuff Mover](#forage-stuff-mover) | `fsm` | Moves foragable and botanizable items from your inventory to the target inventories. Optionally you can toggle the moving of rocks or rare items on and off. |
| [Forager](#forager) | `fg` | Can forage, botanize, collect grass and flowers in an area surrounding player. Bot can be configured to process rectangular area of any size. Picked items, to prevent the inventory overflow, will be put to the containers. The name of containers can be configured. Containers only in root directory of player's inventory will be taken into account. Bot can be configured to drop picked items on the floor.  |
| [Forester](#forester) | `fr` | A forester bot. Can pick and plant sprouts, cut trees/bushes and gather the harvest in 3x3 area around player. Bot can be configured to process rectangular area of any size. Sprouts, to prevent the inventory overflow, will be put to the containers. The name of containers can be configured. Containers only in root directory of player's inventory will be taken into account. New item names can be added(harvested fruits for example) to be moved to containers too. Steppe and moss tiles will be cultivated if planting is enabled and player have shovel in his inventory. Overaged trees are pruned by default (can be toggled off) unless deforestation is on, then they are cut down.  |
| [Ground Item Getter](#ground-item-getter) | `gig` | Collects items from the ground around player. |
| [Healing](#healing) | `h` | Heals the player's wounds with cotton found in inventory |
| [Improver](#improver) | `i` | Improves selected items in provided inventories. Tools searched from player's inventory. Items like water or stone searched before each improve, actual instruments searched one time before improve of the first item that must be improved with this tool. Tool for improving is determined by improve icon that you see on the right side of item row in inventory. For example improve icons for stone chisel and carving knife are equal, and sometimes bot can choose wrong tool. Use "ci" key to change the chosen instrument. |
| [Item Mover](#item-mover) | `im` | Moves items from your inventory to the target destination. |
| [Meditation](#meditation) | `md` | Meditates on the carpet. Assumes that there are no restrictions on meditation skill. |
| [Miner](#miner) | `m` | Mines rocks and smelts ores. |
| [Multi Item Mover](#multi-item-mover) | `mim` | Moves many sets of items to their own containers |
| [Pathing](#pathing) | `pt` | Bot that can perform pathfinding to accomplish its various tasks |
| [Pile Collector](#pile-collector) | `pc` | Collects piles of items to bulk containers. Default name for target items is "dirt" |
| [Prospector](#prospector) | `pr` | Prospects selected tile |
| [RMI](#rmi) | `rmi` | Remotely control other clients |
| [Seller](#seller) | `s` | Sells items to tokens |
| [Tree Cutter](#tree-cutter) | `tc` | Cuts trees and chops up the felled ones |
| [Unfinished Finisher](#unfinished-finisher) | `uf` | Finds unfinished items on the ground near the player, adds each to the crafting window and pulls the materials it still needs out of bulk storage bins until it is finished |

## Archeo

`bot ac` - Investigates tiles and identifies fragments

| Key | Name | Description |
|---|---|---|
| `area [<tiles ahead> <tiles to the right>]` | Area Mode | Start the area processing mode for an area of the given size, starting from the bottom left corner where the player stands and facing forward. While it is running, the same size (or no arguments) stops it and a different size resizes it |
| `area_speed <tiles per second\|walk>` (also `areaspeed`) | Area Speed | Set the moving speed for area mode in tiles per second (0.01 to 100; 1 tile is 4 meters), or "walk" for the player's normal walking speed, which is the default |
| `at` | Add Target | Add the inventory under the mouse cursor to identify fragments in |
| `co` | Fragment Combining | Toggle fragment combining |
| `ct` | Clear Targets | Clear inventories to identify fragments in |
| `id` | Identifying | Toggle identifying |
| `iv` | Investigating | Toggle investigating |
| `sh` | Shovel | Toggle investigating with shovel instead of trowel |

## Archer

`bot ar` - Automatically shoots at selected target with currently equipped bow. When the string breaks tries to place a new one. Deactivates on target death.

| Key | Name | Description |
|---|---|---|
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.9 (90%) |
| `string` | String | String the equipped bow with a bow string from the inventory |

## Assistant

`bot a` - Assists player in various ways

| Key | Name | Description |
|---|---|---|
| `b` | Butchering | Toggle butchering of corpses on the ground |
| `bu` | Burying | Toggle burying of corpses on the ground |
| `bua` | Bury All | Toggle burying corpses with the "Bury all" action (default) vs the normal bury action |
| `bub <keyword>` | Add Corpse Blacklist | Add keywords (comma separated) to the corpse blacklist. Corpses with names containing them are not buried. "rift" is in the blacklist by default |
| `bubc` | Clear Corpse Blacklist | Clear the corpse blacklist |
| `bud <milliseconds>` | Bury Delay | Set the delay before burying corpses (to allow other bots time to move items). Default 2.5s. A plain number is milliseconds; 30s, 25m or 1h also work. |
| `c [<spell>]` (also `cast`) | Casting | Toggle automatic casts of spells (if the player has enough favor). Needs a statuette in the inventory. With a spell abbreviation the spell is chosen and casting is turned on (or kept on). The default spell is Dispel. You can see the list of available spells with the "ls" key |
| `cleanup` | Trash Cleaning | Toggle automatic cleaning of the selected trash heap. The timeout between cleanings can be configured separately |
| `cleanupid <id>` | Trash By ID | Turn on automatic cleaning of the trash bin with the provided id (changes the trash bin if cleaning is already on) |
| `cleanupt <milliseconds>` | Trash Timeout | Change the timeout between trash cleanings. Default 5s. A plain number is milliseconds; 30s, 25m or 1h also work. |
| `cwov` (also `wov`) | Wisdom of Vynora | Toggle automatic casts of Wisdom of Vynora spell. Turns other spellcasts off |
| `eat` | Eating | Toggle automatic eating of the food the user is pointing at |
| `groom` | Grooming | Toggle grooming of creatures |
| `kb` | Kindling Burning | Toggle automatic burning of kindlings in player's inventory. AssistantBot will combine the kindlings and burn them using the selected forge. The timeout of burns can be configured separately |
| `kbid <id>` | Kindling By Forge ID | Turn on automatic kindling burns at the forge with the provided id (changes the forge if burning is already on) |
| `kbt <milliseconds>` | Kindling Timeout | Change the timeout between kindling burns. Default 10s. A plain number is milliseconds; 30s, 25m or 1h also work. |
| `l` | Lockpicking | Toggle automatic lockpicking. The target chest should be beneath the user's mouse |
| `lid <id>` | Lockpick By ID | Turn on automatic lockpicking of the target chest with the provided id (changes the chest if lockpicking is already on) |
| `ls` | List Spells | Show the list of available spells for autocasting |
| `lt <milliseconds>` | Lockpick Timeout | Change the timeout between lockpickings. Default 10m 10s. A plain number is milliseconds; 30s, 25m or 1h also work. |
| `lumpcombine` | Lump Combining | Toggle automatic combining of (hot) lumps |
| `lumpheating` | Lump Heating | Toggle automatic lump heating by swapping lumps into/out of the hovered container |
| `notarget` | No Target | Toggle automatic clearing of the targeted creature if it is too far away |
| `p` | Praying | Toggle automatic praying at the selected altar. The timeout between prayers can be configured separately. |
| `pave <item name>` | Pave | Pave the hovered tile with an unused item of the given name from the inventory |
| `pavec <item name>` | Pave Corner | Pave the hovered tile corner with an unused item of the given name from the inventory |
| `paveclear` | Clear Paving | Forget which items have already been used for paving |
| `pc <count>` | Prayer Count | Set the number of prayers to be queued. If 0 (default) then as many as the action queue allows |
| `pid <id>` | Pray By Altar ID | Turn on automatic praying at the altar with the provided id (changes the altar if praying is already on) |
| `pis` | Pray On Selected Item | Turn on automatic praying on the selected inventory item (e.g. prayer beads). Select the item in your inventory first. |
| `ps <stamina>` | Prayer Stamina | Set the minimal stamina (0 to 1) needed for praying. Default is 0.5 |
| `pt <milliseconds>` | Prayer Timeout | Change the timeout between prayers. Default 25m. A plain number is milliseconds; 30s, 25m or 1h also work. |
| `s` (also `sac`) | Sacrificing | Toggle automatic sacrificing at the selected altar. The timeout between sacrifices can be configured separately. ("s" means stamina in most other bots; "sac" also works here) |
| `sid <id>` | Sacrifice By ID | Turn on automatic sacrifices at the altar with the provided id (changes the altar if sacrificing is already on) |
| `st <milliseconds>` (also `sact`) | Sacrifice Timeout | Change the timeout between sacrifices. Default 20m 30s. A plain number is milliseconds; 30s, 25m or 1h also work. ("st" means set target in most other bots; "sact" also works here) |
| `v` | Verbose | Toggle verbose mode. In verbose mode the AssistantBot will output additional info to the console |
| `w` | Drinking | Toggle automatic drinking of the liquid the user is pointing at |
| `wid <id>` | Drink By ID | Turn on automatic drinking of the liquid with the provided id (changes the target if drinking is already on) |

## Bulk Item Getter

`bot big` - Automatically transfers items to player's inventory from configured bulk storages. The n-th  source item will be transferred to the n-th target item

| Key | Name | Description |
|---|---|---|
| `c <quantity>` (also `sq`) | Stock Quantity | Set quantity of source items to keep stocked in target, 0 to move as many as possible. ("c" means clicks in most other bots; "sq" also works here) |
| `isc <index>` | Select Set | Choose an item spec to operate on |
| `isd` | Delete Set | Delete currently chosen item spec |
| `isl` | List Sets | List item specs |
| `isn` | New Set | Create a new item spec |
| `ss` | Set Source | Set the source item for chosen spec (in bulk storage) to what the user is currently pointing to |
| `ssxy` | Source XY | Find source item(s) for chosen spec from a fixed point at current cursor position |
| `st` | Set Target | Set the target item for chosen spec to what the user is currently pointing to |

## Container Item Getter

`bot cig` - Retrieves items from containers

| Key | Name | Description |
|---|---|---|
| `a <item name>` | Add Item | Add item names to be pulled. Separate several names with commas |
| `c` (also `clear`) | Clear Items | Clear list of items to pull ("c" means clicks in most other bots; "clear" also works here) |
| `cs` | Clear Sources | Clear list of source containers |
| `ss` (also `as`) | Add Source | Add the container window under the mouse to the sources to pull from (several can be added; "as" also works) |
| `v` | Verbose | Toggle verbose messages |

## Crafter

`bot c` - Automatically does crafting operations using items from crafting window. New crafting operations are not starting until an action queue becomes empty. This behaviour can be disabled. 

| Key | Name | Description |
|---|---|---|
| `an <clicks>` (also `c`) | Clicks | Set the crafting window's action number: how many crafting operations each click on continue/create does (1 to 100) |
| `cs` | Combine Sources | Combine source items(on the left side of crafting window) |
| `ct` | Combine Targets | Combine target items(on the right side of crafting window) |
| `ctimeout <milliseconds>` | Combine Timeout | Set how often items are combined (0 to 1h). Turning combining on sets 10s when it is 0. A plain number is milliseconds; 30s, 25m or 1h also work. |
| `noan` (also `check`) | Check Action Queue | Toggle checking the action queue before each crafting operation. On by default: CrafterBot starts crafting operations only when the queue is empty |
| `nosort` (also `sort`) | Sort By Weight | Toggle sorting the source and target items by weight. Off by default |
| `r` | Repair | Toggle the source item repairing (on the left side of crafting window). Usually it is an instrument. When the source item gets 10% damage player will repair it automatically |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.96 (96%) |
| `s1s` (also `single`) | Single Source | Toggle putting a single item into the source slot of the crafting window |
| `ss <item name>` | Set Source | Set the source item name. CrafterBot will place item with provided name from your inventory to the source slot(on the left side of crafting window). The name may contain spaces |
| `ssid <item id>` | Source By ID | Set an item with provided id to the source slot(on the left side of crafting window) |
| `ssxy` | Source XY | Set the source item fixed point. CrafterBot will place item from that fixed point of screen to the source item slot(on the left side of crafting window) |
| `st <item name>` | Set Target | Set the target item name. CrafterBot will place item with provided name from your inventory to the target slot(on the right side of crafting window). The name may contain spaces |
| `stxy` | Target XY | Set the target item fixed point. CrafterBot will place item from that fixed point of screen to the target item slot(on the right side of crafting window) |
| `u` | Unfinished Mode | Toggle the special mode in which CrafterBot will place an item to the target item slot which is at the top of "Needed items" list |

## Digger

`bot d` - Does the dirty job

| Key | Name | Description |
|---|---|---|
| `area [<tiles ahead> <tiles to the right>]` | Area Mode | Start the area processing mode for an area of the given size, starting from the bottom left corner where the player stands and facing forward. While it is running, the same size (or no arguments) stops it and a different size resizes it |
| `area_speed <tiles per second\|walk>` (also `areaspeed`) | Area Speed | Set the moving speed for area mode in tiles per second (0.01 to 100; 1 tile is 4 meters), or "walk" for the player's normal walking speed, which is the default |
| `c <clicks>` | Clicks | Set how many actions the bot queues each time (1 to 100; the game ignores more than your action queue holds). Default: your action queue size |
| `d [<height>]` | Dig | Dig until the specified height (in slopes) is reached. With a height it sets the height and turns digging on; without one it turns digging off |
| `dd [on\|off] [<item name>]` | Discard Dirt | DESTROYS items for good. "dd on" or "dd <name>" makes the bot destroy every item named exactly "dirt" (or the name, e.g. sand, clay) lying loose in your inventory, not in containers, while a dig mode is active; "dd off" stops it; "dd" alone shows the state. Only matters with the plain Dig action: with Dig to pile (the default, see dtp) dug dirt goes to a pile on the ground |
| `dtile [<height>]` | Tile Digging | Dig all 4 corners of the current tile until the specified height (in slopes) is reached. With a height it turns tile digging on; without one it turns it off. The digger walks between the tile corners at the area speed (see the area_speed key) |
| `dtp` | Dig To Pile | Toggle the use of "Dig to pile" action instead of "Dig" |
| `l` | Levelling | Toggle the levelling of selected tile |
| `la [<height>]` | Area Levelling | Level the area around player to the specified height (in slopes). With a height it turns area levelling on; without one it turns it off |
| `r` | Repair | Toggle the repairing of the tool |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.95 (95%) |
| `sm` (also `smine`) | Surface Mining | Toggle the surface mining. The bot will do the same but with the pickaxe on the rock |
| `tool` | Tool | Set the digging tool from selected inventory item |

## Farmer

`bot f` - Tends the fields, plants the seeds, cultivates the ground, collects harvests

| Key | Name | Description |
|---|---|---|
| `and <item name>` (also `a`) | Add Drop Item | Add item names to drop on the ground. Separate several names with commas |
| `area [<tiles ahead> <tiles to the right>]` | Area Mode | Start the area processing mode for an area of the given size, starting from the bottom left corner where the player stands and facing forward. While it is running, the same size (or no arguments) stops it and a different size resizes it |
| `area_speed <tiles per second\|walk>` (also `areaspeed`) | Area Speed | Set the moving speed for area mode in tiles per second (0.01 to 100; 1 tile is 4 meters), or "walk" for the player's normal walking speed, which is the default |
| `c` (also `cu`) | Cultivation | Toggle the dirt cultivation ("c" means clicks in most other bots; "cu" also works here) |
| `d` | Dropping | Toggle the dropping of harvested items. Add item names to drop by "and" key |
| `dl <count>` | Drop Limit | Set the drop limit, configured number of harvests won't be dropped |
| `ft` | Farm Tending | Toggle the farm tending |
| `h` | Harvest Mode | Toggle the harvesting |
| `p [seeds name]` | Planting | Turn the planting on with the name of the seeds to plant (or change the seeds), or turn it off without a name |
| `r` | Repair | Toggle the tool repairing |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.9 (90%) |

## Flower Planter

`bot fp` - Skills up player's gardening skill by planting and picking flowers in surrounding area

| Key | Name | Description |
|---|---|---|
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.96 (96%) |

## Forage Stuff Mover

`bot fsm` - Moves foragable and botanizable items from your inventory to the target inventories. Optionally you can toggle the moving of rocks or rare items on and off.

| Key | Name | Description |
|---|---|---|
| `at` (also `st`) | Set Target | Set (replace) the target: the container under the mouse. Foragable and botanizable items will be moved to it. Using it again switches to the new container, there is only one target |
| `mr` (also `rocks`) | Move Rocks | Toggle moving of rocks |
| `r` (also `rares`) | Move Rares | Toggle moving of rare items |

## Forager

`bot fg` - Can forage, botanize, collect grass and flowers in an area surrounding player. Bot can be configured to process rectangular area of any size. Picked items, to prevent the inventory overflow, will be put to the containers. The name of containers can be configured. Containers only in root directory of player's inventory will be taken into account. Bot can be configured to drop picked items on the floor. 

| Key | Name | Description |
|---|---|---|
| `area [<tiles ahead> <tiles to the right>]` | Area Mode | Start the area processing mode for an area of the given size, starting from the bottom left corner where the player stands and facing forward. While it is running, the same size (or no arguments) stops it and a different size resizes it |
| `area_speed <tiles per second\|walk>` (also `areaspeed`) | Area Speed | Set the moving speed for area mode in tiles per second (0.01 to 100; 1 tile is 4 meters), or "walk" for the player's normal walking speed, which is the default |
| `b` | Botanizing | Toggle the botanizing |
| `bt <type>` | Botanize Type | Set the botanizing type. Use the "btl" key to see the available types |
| `btl` | Botanize Types | Show the list of botanizing types |
| `c <clicks>` | Clicks | Set how many actions the bot queues each time (1 to 100; the game ignores more than your action queue holds). Default: your action queue size |
| `d` | Drop | Toggle the dropping of collected items to the ground |
| `dfa <item name>[, <item name>...]` (also `a`) | Add Item | Add item name(s) to the drop filter, separated by commas. Items whose name contains a filter name won't be dropped |
| `dfc` (also `clear`) | Clear Items | Clear the drop filter |
| `dwf` | Drop When Full | Change drop mode between drop when full inventory or drop after every action |
| `f` | Forage | Toggle the foraging |
| `ft <type>` | Forage Type | Set the foraging type. Use the "ftl" key to see the available types |
| `ftl` | Forage Types | Show the list of foraging types |
| `g` | Grass | Toggle the grass gathering |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.9 (90%) |
| `scn <container name>` | Container Name | Set the name of the containers to put the foraged items in (may contain spaces) |
| `v` | Verbose | Toggle the verbose mode. Additional information will be shown in console during the work of the bot in verbose mode |

## Forester

`bot fr` - A forester bot. Can pick and plant sprouts, cut trees/bushes and gather the harvest in 3x3 area around player. Bot can be configured to process rectangular area of any size. Sprouts, to prevent the inventory overflow, will be put to the containers. The name of containers can be configured. Containers only in root directory of player's inventory will be taken into account. New item names can be added(harvested fruits for example) to be moved to containers too. Steppe and moss tiles will be cultivated if planting is enabled and player have shovel in his inventory. Overaged trees are pruned by default (can be toggled off) unless deforestation is on, then they are cut down. 

| Key | Name | Description |
|---|---|---|
| `aim <item name>[, <item name>...]` (also `a`) | Add Item | Add item name(s), separated by commas, to move into the containers along with sprouts |
| `area [<tiles ahead> <tiles to the right>]` | Area Mode | Start the area processing mode for an area of the given size, starting from the bottom left corner where the player stands and facing forward. While it is running, the same size (or no arguments) stops it and a different size resizes it |
| `area_speed <tiles per second\|walk>` (also `areaspeed`) | Area Speed | Set the moving speed for area mode in tiles per second (0.01 to 100; 1 tile is 4 meters), or "walk" for the player's normal walking speed, which is the default |
| `asb <tree name>[, <tree name>...]` | Add Sprout Blacklist | Add tree type(s), separated by commas, to not pick sprouts from |
| `atb <tree name>[, <tree name>...]` | Add Tree Blacklist | Add blacklisted tree type(s), separated by commas. Those trees are skipped |
| `atw <tree name>[, <tree name>...]` | Add Tree Whitelist | Add whitelisted tree type(s), separated by commas. When the whitelist is not empty only those trees are processed |
| `c <clicks>` | Clicks | Set how many actions the bot queues each time (1 to 100; the game ignores more than your action queue holds). Default: your action queue size |
| `ca` | Cut All Sprouts | Toggle the cutting of sprouts from all trees |
| `cs` | Cut Shriveled | Toggle the cutting of shriveled trees |
| `csb` | Clear Sprout Blacklist | Clear blacklisted tree types for sprout picking |
| `ctb` | Clear Tree Blacklist | Clear blacklisted tree types |
| `ctw` | Clear Tree Whitelist | Clear whitelisted tree types |
| `df` | Deforestation | Toggle the cutting of all trees (deforestation) |
| `h` | Harvest Mode | Toggle the harvesting |
| `p` | Planting | Toggle the planting |
| `po` | Prune Overaged | Toggle the pruning of overaged trees (on by default). Ignored while deforestation is on |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.95 (95%) |
| `scn <container name>` | Container Name | Set the name of the containers to put sprouts/harvest in (may contain spaces) |

## Ground Item Getter

`bot gig` - Collects items from the ground around player.

| Key | Name | Description |
|---|---|---|
| `a <item name>` | Add Item | Add item names to the search list. Separate several names with commas, e.g. "log, small rock" |
| `clear` | Clear Items | Clear the item name list |
| `d <distance>` | Distance | Set the distance (in meters, 1 tile is 4 meters) the bot should look around player in search for items |

## Healing

`bot h` - Heals the player's wounds with cotton found in inventory

| Key | Name | Description |
|---|---|---|
| `md <damage>` | Min Damage | Only treat wounds with damage greater than this value (0 to 100) |

## Improver

`bot i` - Improves selected items in provided inventories. Tools searched from player's inventory. Items like water or stone searched before each improve, actual instruments searched one time before improve of the first item that must be improved with this tool. Tool for improving is determined by improve icon that you see on the right side of item row in inventory. For example improve icons for stone chisel and carving knife are equal, and sometimes bot can choose wrong tool. Use "ci" key to change the chosen instrument.

| Key | Name | Description |
|---|---|---|
| `at` | Add Target | Add the inventory under the mouse cursor. Selected items in this inventory will be improved. |
| `ci` (also `tool`) | Change Instrument | Use the tool selected in your inventory instead of the instrument chosen before (like the "tool" key of other bots) |
| `ct` | Clear Targets | Remove all target inventories |
| `g` | Ground | Toggle the ground mode. Set the skill first by "ss" key |
| `ls` | List Skills | List available improving skills |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.8 (80%) |
| `ss <skill abbreviation>` (also `skill`) | Set Skill | Set the skill ("ss" sets the source in other bots; "skill" also works here). Only tools from that skill will be used. You can list available skills using "ls" key. Use "ToolSkill.UNKNOWN.abbreviation" to determine the skill by the material of improved item (default) |

## Item Mover

`bot im` - Moves items from your inventory to the target destination.

| Key | Name | Description |
|---|---|---|
| `a <item name>` | Add Item | Add item names to move to the targets. Separate several names with commas. The maximum weight of moved item can be configured with "sw" key |
| `clear` | Clear Items | Clear the item name list |
| `fl` | First Level Only | Toggle the moving of only first level items of your inventory. Items that match added keywords but lying inside a group or a container will not be touched. Enabled by default |
| `r` (also `rares`) | Move Rares | Toggle the moving of rare items. Disabled by default. |
| `st` | Set Target | Set the target item(under mouse pointer). Items from your inventory will be moved inside this item if it is a container or next to it otherwise. |
| `stc <container name>` | Target Container | Set the target container(under mouse pointer) with another containers inside. Items from your inventory will be moved to containers with provided name. Bot will try to put 100 items inside each container. But you can change this value using "stcn" key. |
| `stcn <count>` | Container Volume | Set the number of items to put inside each container. Use with "stc" key |
| `stid <id>` | Target By ID | Set the id of target item. Items from your inventory will be moved inside this item if it is a container or next to it otherwise. |
| `str` | Target Container Root | Set the target container(under mouse pointer). Items from your inventory will be moved to the root directory of that container. |
| `sw <weight>` | Max Weight | Set the maximum weight for item to be moved, 0 for any weight. Affects the last added item name. |

## Meditation

`bot md` - Meditates on the carpet. Assumes that there are no restrictions on meditation skill.

| Key | Name | Description |
|---|---|---|
| `c <clicks>` | Clicks | Set how many actions the bot queues each time (1 to 100; the game ignores more than your action queue holds). Default 3 |
| `rt <milliseconds>` | Repair Timeout | Set how often the meditation rug is repaired. Default 1 min. A plain number is milliseconds; 30s, 25m or 1h also work. |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.5 (50%) |

## Miner

`bot m` - Mines rocks and smelts ores.

| Key | Name | Description |
|---|---|---|
| `area` (also `area3`) | Area Mining | Set the 3x3 area mining mode in which bot will mine the 3x3 area around player (takes no arguments, unlike the sized area mode of other bots) |
| `at <min quality>` | Add Target | Add the target (under the mouse cursor) for lumps with provided minimum quality (0-100) |
| `ati <min quality>` | Add Target Inventory | Add the target inventory (under the mouse cursor) for lumps with provided minimum quality (0-100) |
| `atid <id> <min quality>` | Add Target By ID | Add the target with provided id for lumps with provided minimum quality (0-100) |
| `c <clicks>` | Clicks | Set how many actions the bot queues each time (1 to 100; the game ignores more than your action queue holds). Default 2 |
| `ct` | Clear Targets | Forget all the lump targets |
| `dir <f\|u\|d>` | Direction | Set mining direction. Possible directions are: f - forward, u - upward, d - downward. Forward is default direction |
| `ds [on\|off] [<shards name>]` | Discard Shards | DESTROYS items for good. "ds on" or "ds <name>" makes the bot destroy every item named exactly as the shard name (default "rock shard", a plural s is fine; a name given here also changes the shard name, see "scn") lying loose in your inventory, not in containers, while a mining mode is set; "ds off" stops it; "ds" alone shows the state. Turning it on turns shard combining off |
| `fixed` | Fixed Tile | Set the fixed tile mining mode. Bot will remember selected tile and mine it |
| `ft` | Front Tile | Set the mining mode in which bot will mine a tile in front of a player |
| `m` | Moving | Toggle the automatic moving forward when bot have no work |
| `o` | Ore Mining | Toggle the mining of ore tiles. Enabled by default |
| `r` (also `rw`) | Reinforced Walls | Toggle the mining of reinforced cave walls, clad ones included (works on a deed where you may mine them). Disabled by default |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.96 (96%) |
| `sc` | Shard Combining | Toggle the combining of shards lying around the player in piles |
| `scn <shards name>` | Shards Name | Set the shard name used by the "sc" (combine) and "ds" (discard) keys. Default "rock shard" |
| `sfn <fuel name>` | Fuel Name | Set a name for the fuel for smelting ores |
| `sft <milliseconds>` | Fuel Timeout | Set how often the smelter is fuelled when smelting ores (1 s to 24 h). Default 5 min. A plain number is milliseconds; 30s, 25m or 1h also work. |
| `sm` (also `smelt`) | Smelting | Toggle the smelting of ores in selected pile. Set the smelter, pile and lump targets first |
| `sp` | Set Pile | Set a pile (under the mouse cursor) for smelting ores |
| `ssm` | Set Smelter | Set a smelter (under the mouse cursor) for smelting ores |
| `st` (also `stile`) | Selected Tile | Set the mining mode in which bot will mine currently selected tile |
| `tool` | Tool | Set the mining tool from selected inventory item |
| `v` | Verbose | Toggle the verbose mode. While verbose bot will show additional info in console |

## Multi Item Mover

`bot mim` - Moves many sets of items to their own containers

| Key | Name | Description |
|---|---|---|
| `a <item name>` | Add Item | Add item names to chosen set. Separate several names with commas |
| `cd` | Collect Destination | Where collected items go: hover a container window to use it, or your inventory window to go back to the inventory (the default) |
| `ci [<item names>]` | Collect Items | Names of the items collect mode takes out of the containers, separated by commas (e.g. pizza), when they differ from the set's own items. Without names, collecting takes the set's own items again |
| `clear` | Clear Items | Clear list of items in chosen set |
| `co` | Collect | Switch the chosen nested set between filling the containers and collecting: collecting takes the set's items (e.g. meal) out of every nested container and moves them to your inventory, or to the window set with cd. With collect items set (ci) the set fills and collects at the same time, and does not fill a container that still holds them |
| `fl` | First Level Only | Toggle moving of only top-level items |
| `isc <index>` | Select Set | Choose item set to operate on |
| `isd` | Delete Set | Delete current item set |
| `isl` | List Sets | Show item sets |
| `isn` | New Set | Create new item set |
| `nc` | Clear Nested | Make the chosen set a plain set again (forgets the source and the nested target) |
| `nh <names>` | Nested Hosts | Words in the names of the windows that count as hosts. Default: oven, forge |
| `nt <container name>` | Nested Target | Fill every container with this name (at any depth) inside every open oven/forge window, taking the set's items from the source. For example: nt frying pan |
| `pc <count>` | Per Container | How many of each item go into every container (those holding fewer get topped up). Default 1 |
| `ss` | Set Source | Set the container window under the mouse as the source of chosen set (nested mode: e.g. a food storage bin) |
| `st` | Set Target | Set target item for chosen set |
| `str` | Target Container Root | Set target container for chosen set |

## Pathing

`bot pt` - Bot that can perform pathfinding to accomplish its various tasks

| Key | Name | Description |
|---|---|---|
| `an` | Avoid Named | Toggle avoiding named creatures while murdering (on by default). Any creature with a hover text (tamed, bred or otherwise named animals) is left alone |
| `ap` | Avoid Passives | Toggle murdering only hostile creatures, leaving passive animals alone |
| `b` | Butchering | Toggle butchering of corpses on the ground while murdering |
| `bu` | Burying | Toggle burying of corpses on the ground while murdering |
| `bua` | Bury All | Toggle burying corpses with the "Bury all" action (default) vs the normal bury action |
| `bub <keyword>[, <keyword>...]` | Add Corpse Blacklist | Add keywords (comma separated) to the corpse blacklist. Corpses with names containing them are not buried. "rift" is in the blacklist by default |
| `bubc` | Clear Corpse Blacklist | Clear the corpse blacklist |
| `bud <milliseconds>` | Bury Delay | Set the delay before burying corpses (to allow other bots time to move items). Default 2.5s. A plain number is milliseconds; 30s, 25m or 1h also work. |
| `follow [<player name>]` | Follow | Follow the player whose name starts with the given text. Without a name it stops following; with a name while following it switches to that player. Needs the bot running |
| `groom` | Grooming | Toggle finding and grooming nearby creatures. Needs the bot running |
| `mb <keyword>[, <keyword>...]` | Add Murder Blacklist | Add keywords (comma separated) to the murder blacklist, matched against the creature's name and hover text. Creatures matching them are never attacked, so named animals (a bred horse's name) can be excluded |
| `mbc` | Clear Murder Blacklist | Clear the murder blacklist |
| `murder` | Murder | Toggle finding and murdering nearby creatures. Needs the bot running |
| `r` | Repair | Toggle automatic repairing of equipped items while murdering. When an equipped item gets 2 damage it is repaired between kills (unrepairable items like summer hats are skipped) |
| `shear` | Shear | Toggle finding and shearing nearby sheep. Needs the bot running |
| `speed <km/h>` | Speed | Set speed at which bot will move, in km/h (the area bots' area_speed key uses tiles per second instead; 1 tile is 4 meters, so 1 tile/s is 14.4 km/h) |
| `walkto [<x> <y>]` | Walk To | Walk to given tile coordinates, or to the hovered tile when none are given. Use it again while walking to stop. Needs the bot running |

## Pile Collector

`bot pc` - Collects piles of items to bulk containers. Default name for target items is "dirt"

| Key | Name | Description |
|---|---|---|
| `cc [container name]` | Custom Container | Set additional container name to search for target items, or clear it when called without a name |
| `mq <quality>` | Min Quality | Set minimum quality (0 to 100) of items to be collected |
| `st [container name]` | Set Target | Set the target bulk inventory(under mouse pointer) to put items to. Provide an optional name of containers inside inventory. Default is "large crate" |
| `stcc <capacity>` (also `capacity`) | Container Capacity | Set how many items go into each target container. Default value is 300 |
| `stn <item name>` (also `name`) | Target Name | Set the name of the items to collect. Default name is "dirt" |

## Prospector

`bot pr` - Prospects selected tile

| Key | Name | Description |
|---|---|---|
| `c <clicks>` | Clicks | Set how many actions the bot queues each time (1 to 100; the game ignores more than your action queue holds). Default 3 |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.9 (90%) |
| `tool` | Tool | Set the prospecting tool from the selected inventory item |

## RMI

`bot rmi` - Remotely control other clients

| Key | Name | Description |
|---|---|---|
| `c` (also `cli`) | Client | Toggle client mode, allowing remote control of this character. Needs the bot running. ("c" means clicks in most other bots; "client" also works) |
| `regaddr <host>:<port>` | Registry Address | Set hostname and port of RMI registry. Change it before turning on server/client mode |
| `s` (also `srv`) | Server | Toggle server mode, allowing sending commands to other characters. Needs the bot running. ("s" means stamina in most other bots; "server" also works) |
| `sl` | Server List | Server mode: list known clients |
| `slr` | Server Refresh | Server mode: refresh list of clients |
| `sr <subcommand> [<args>]` | Server Dispatch | Server mode: dispatch a command to every character. Use `sr help` to list the subcommands |

## Seller

`bot s` - Sells items to tokens

| Key | Name | Description |
|---|---|---|
| `a <item name>` | Add Item | Add item names to be sold. Separate several names with commas |
| `b <item name>` | Add Blacklist | Add blacklisted item names. Separate several names with commas |
| `ca` (also `clear`) | Clear Items | Clear list of items to sell |
| `cb` | Clear Blacklist | Clear blacklisted item names |
| `gems` | Gems | Set up bot to sell common (non-star) gems |
| `sc <count>` | Sell Count | Set max queued sell actions |
| `st` | Set Target | Set the selected settlement token to sell to |

## Tree Cutter

`bot tc` - Cuts trees and chops up the felled ones

| Key | Name | Description |
|---|---|---|
| `a <age>` | Age Limit | Set minimal tree age for chopping by name or abbreviation, e.g. "oa" or "old" (see the "al" key). Chop all trees by default |
| `al` | Age List | Show the tree ages and their abbreviations |
| `area [<tiles ahead> <tiles to the right>]` | Area Mode | Start the area processing mode for an area of the given size, starting from the bottom left corner where the player stands and facing forward. While it is running, the same size (or no arguments) stops it and a different size resizes it |
| `area_speed <tiles per second\|walk>` (also `areaspeed`) | Area Speed | Set the moving speed for area mode in tiles per second (0.01 to 100; 1 tile is 4 meters), or "walk" for the player's normal walking speed, which is the default |
| `b` | Bush Cutting | Toggle bush cutting. Enabled by default |
| `c <clicks>` | Clicks | Set how many actions the bot queues each time (1 to 100; the game ignores more than your action queue holds). Default: your action queue size |
| `ch` | Chop Felled | Toggle chopping up the felled trees near the player with the same tool. Enabled by default |
| `d <distance>` | Distance | Set the distance (in meters) the bot should look around the player in search for a felled tree |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.96 (96%) |
| `sp` | Sprout Cutting | Toggle sprouting trees cutting. Enabled by default |
| `tool` | Tool | Use the item selected in your inventory as the cutting tool (a hatchet is looked up on start otherwise) |
| `tt <tree types>` | Tree Type | Set tree types for chopping, e.g. "birch oak" or "birch, oak". Use "all" to chop all trees again (the default) |

## Unfinished Finisher

`bot uf` - Finds unfinished items on the ground near the player, adds each to the crafting window and pulls the materials it still needs out of bulk storage bins until it is finished

| Key | Name | Description |
|---|---|---|
| `c <count>` (also `pull`) | Pull Count | Set how many of an ingredient the bot pulls from the bin at a time (it never pulls more than the item still needs). ("c" means clicks in most other bots; "pull" also works here) |
| `csb` | Clear Bins | Forget all the bins |
| `d <distance>` | Distance | Set the distance (in meters) the bot should look around the player in search for unfinished items |
| `s <threshold>` | Stamina | Set the stamina threshold: the bot only works while stamina + damage is above it. Give 0 to 2 (e.g. 0.9) or a percentage from 3 to 100 (e.g. 90). Default 0.96 (96%) |
| `sb` | Add Bin | Add the bulk storage bin window under the cursor as a place to pull ingredients from (several can be added) |
