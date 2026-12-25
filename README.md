# WurmHelper

**Attention!!**

I personally used this mod only on servers where client modes were not prohibited. 
Obey the server rules and **_don't use this mod if autoclickers, macros or another automation tools were banned on the server_**

**Usage:**

Type `info` in the game console to see the list of available commands, and `info bots`
(or `bot list`) for the list of bots and which ones are running.

Bots are controlled with `bot <bot> <key> [arguments]`:

  * `<bot>` is the bot's abbreviation or its full name, e.g. `bot tc` or `bot tree cutter`
  * `bot <bot>` shows what the bot does and lists all of its keys with their arguments
  * `bot <bot> on` starts the bot, `bot <bot> off` stops it, `bot <bot> pause` pauses/resumes it
  * `bot <bot> status` shows the bot's current settings
  * `bot <bot> info <key>` shows a key's usage and description (and the current value for timeout, stamina and clicks)
  * keys can be typed by their short name, full name or an alias: `bot tc s 0.9` is the same as `bot tc stamina 0.9`.
    Renamed keys keep their old names as aliases, so existing keybinds keep working
  * the common short keys mean the same in every bot that has them: `s` stamina, `c` clicks, `r` repair,
    `st` set target, `tool` tool, `area` area mode, `a`/`clear` add/clear items, `at`/`ct` add/clear targets.
    A few older keys differ (e.g. `s` is sacrificing in the assistant); their descriptions say so and give an alias
    (`bot a sac`)
  * bots can be configured before they are started: `bot m c 3` on a stopped miner remembers the setting
    for when you run `bot m on`. You can also configure and start in one go: `bot m on c 3`
  * stamina thresholds are compared with stamina + damage, so they take a value between 0 and 2,
    or a percentage from 3 to 100: `bot tc s 90` is the same as `bot tc s 0.9`. Each bot's default is in its key description
  * clicks (how many actions are queued each time) take 1 to 100 in every bot
  * timeouts and delays take milliseconds, or a number with `s`, `m` or `h`: `bot d t 500`, `bot a pt 25m`
  * toggles report as `<Setting>: on` / `<Setting>: off`, the same words `status` uses
  * names can be several words, and lists are comma separated: `bot cig a small barrel, large crate`
  * `bot list` shows all bots and their state, `bot pause` pauses/resumes all running bots, `bot off` stops them
  * a bot started without a mode says so (e.g. `bot m on` without `st`/`ft`/`area`/`fixed`, or on the surface)

See [COMMANDS.md](COMMANDS.md) for every bot and key.

**Keys that destroy items:**

The digger's `dd` (discard dirt) and the miner's `ds` (discard shards) **destroy items for good**. Both work the same way:

  * `bot d dd` / `bot m ds` alone only shows whether it is on; it never switches anything
  * `bot d dd on` turns it on, `bot d dd sand` (or `dd on sand`) also sets the item name, `bot d dd off` turns it off
  * only items named exactly that (ignoring case and a plural s, so `rock shard` matches `rock shards`) lying loose in
    your inventory are destroyed - not items inside containers - and only while the bot has a dig/mining mode set
  * turning it on shows a red `[!]` warning, repeated when the bot starts; what was destroyed is reported as
    `Destroyed N x <name>` in the console (at most every 30 seconds)
  * the digger uses "Dig to pile" by default (`dtp` switches), which leaves dug dirt on the ground, so `dd` only
    matters with the plain Dig action. The miner's `ds` shares the shard name with `sc` (set by `scn` or `ds <name>`)

**Keybinds:**

If you bind console commands to keys, these work well:

  * `bot pause` and `bot off` to pause or stop everything quickly
  * keys that pick the container or item under the mouse (for example the item mover's target key) -
    hover the container and press the key
  * toggles like `bot a w` (assistant drinking)

With `OnscreenFeedback` on (the default), state changes show on screen too, so you can use keybinds with
the console closed. Set `PrefillConsoleInput=false` if you don't want commands to rewrite the console input line.

**Merged mods:**

WurmHelper includes these client mods, so they don't need to be installed separately:
UI Scale, Archeology Grouping, Improved Compass, WurmEspRevisited, EZBulk, Fish Buddy, FreecamMod,
Improved Improve, Live HUD Map, Skill Gain Tracker, Time Lock, Max Toolbelt, Better Tooltips, Render Tweaks and SkloGraphics.
See [modules/README.md](modules/README.md) for their authors, licenses and console commands.

  * **Remove the separate copies** of these mods from your `mods` folder (their `.properties` file and folder).
    A mod that is still installed separately is skipped by WurmHelper, so nothing gets applied twice.
  * Each mod's settings now live in `mods/WurmHelper/<id>.properties` (for example `mods/WurmHelper/uiscale.properties`).
    Copy your old settings there, without the `classname`, `classpath` and `sharedClassLoader` lines.
  * Switch a mod off with `module.<id>=false` in `mods/WurmHelper.properties`.
  * Type `modules` in the console to see which mods are on.

**Options:**

Set these in `mods/WurmHelper.properties`:

| Option | Default | Effect |
|---|---|---|
| `NoBlessings` | `false` | Hide the periodic "Ildar blesses you!" message |
| `ConsoleMsgColor` | `0.5,1.0,1.0` | Colour (r,g,b from 0 to 1) of the mod's console messages |
| `AlertColor` | `1.0,0.4,0.4` | Colour (r,g,b from 0 to 1) of on-screen alerts, which also start with `[!]` |
| `OnscreenFeedback` | `true` | Also show bot state changes on screen |
| `AlarmOnStop` | `false` | Play a sound when a bot stops by itself (error, missing tool...). Off by default - turn it on if you leave bots running unattended |
| `PrefillConsoleInput` | `true` | Put the last bot command back into the console input line |
| `module.<id>` | `true` | Turn a merged mod on or off (ids are listed in [modules/README.md](modules/README.md)) |

A bot that stops by itself always shows an on-screen `[!]` alert, whatever `OnscreenFeedback` is set to.

**Build:**

This is a Wurm Unlimited client mod for Ago's mod loader. The project is a
Maven multi-module build and is compiled for Java 8.

Requirements:

  1) JDK 8
  2) Maven
  3) Wurm Unlimited client/mod loader jars available in one directory

By default Maven looks for the Wurm jars in:

`C:\Program Files (x86)\Steam\steamapps\common\Wurm Unlimited\WurmLauncher`

If your Wurm Unlimited install is somewhere else, pass the location with
`-Dclient.location`.

Build the release zip with:

`mvn install`

Or, with a custom Wurm jar directory:

`mvn install -Dclient.location="C:\path\to\WurmLauncher"`

The build output is `WurmHelper.zip` in the repository root.

**What mod can do:**

  1) Automatic crafting
  2) Automatic mining and smelting
  3) Automatic forestry
  4) Automatic foraging and botanizing
  5) Some tools for automatic inventory items management
  6) Automatic item improving
  7) Another various things, making the gameplay easier
  
  You can join the discord channel with this link - https://discord.gg/GpqWrtF
  There you can send us your suggestions, found bugs and errors. Or just express your support with a couple of warm words
