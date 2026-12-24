# Changelog

## 2026.12.8 (fabric-26.1.2, neoforge-1.20.1)

- Fixed: the NeoForge build for Minecraft 1.20.1 crashed, and its texts and small font did not load.
- New: on NeoForge for Minecraft 1.20.1, items dragged out of JEI, REI or EMI drop onto the void list, as on the other loaders.
- Fixed: on Fabric 26.1.2, the mod logged a mixin configuration error at startup.

## 2026.12.7 (every Minecraft version and loader; needs Barely Core 2026.12.19 or later, 2026.12.20 on Forge 26.x)

- The sort and gear buttons never appear on a container with output slots (furnaces, machines) or on top of an output slot.
- The menu button shows a gear, and it and the sort button have swapped places.
- The group menu is Barely Core's dropdown list (left-aligned text, no thick border), and the void list panel is drawn with Barely Core's panel, slots and theme colors, with a close button beside the title and a trash can button that clears the list.
- "Tools: at 1 durability": a tool on its last use with no replacement no longer breaks blocks, hits, or is used up by right-clicking.
- A broken tool's replacement is put in its slot before anything can be picked up into it, and listed items are voided as they are picked up.
- Shift+drag and the other mouse tweaks work on the chest side of Thorough Chests again.
- Two worn-out tools of the same kind no longer trade places every tick with "Tools: at 1 durability" on.
- Broken tools are replaced again: any other of the same item takes its place, whatever its durability.
- Void lists are kept per world (the old shared list moves to the first world opened). Voiding can be switched off and on from the menu, the menu button has a red corner while items are being voided, and each voided item shows a short message with a sound.

## 2026.12.5 (all Minecraft versions and loaders)

- The sort, menu and settings buttons are 2 px smaller.
- Built on Barely Core (required, 2026.12.8 or later): settings, the sort packet, key mappings and server events go through Core on every loader and version. The three buttons on each inventory group are Core glyph buttons, and the gear opens a full settings screen built by Core (Sorting, Autofill, Tweaks, Display). Settings are now in `config/barelysorts.toml`; an older `barelysorts-client.toml` is imported once and renamed to `.back`, and locked slots move to `config/barelysorts-locks.json`.
- Mouse tweaks, built in. Right-drag with a stack on the cursor puts one item in each slot crossed. Left-drag with a stack on the cursor gathers the same item into it. Shift+left-drag quick-moves every slot crossed. The wheel moves one item out of the slot under the mouse (scroll down) or brings one of the same kind in (scroll up), with options for direction, search order and items per notch. Crafting results and other output slots are left alone. Works in the creative inventory tab.
- Ctrl+click moves the clicked stack into stacks of the same item the other inventory already has, and never into an empty slot; nothing moves when there is no match. Ctrl+Shift+click moves every item of that type to the other inventory. These replace the older Ctrl-click (one item) and Ctrl+Shift-click moves on builds that have the tweaks.
- Every move is an ordinary container click, so it works on any server, and locks and the void list apply as usual.
- Menus that override `clicked` (terminals, crafting stations) are detected: only the player's inventory takes part there, and moves into the menu go only through its own quick-move. Mods can mark slots with `BarelySortsApi.tweakRole` or `TweakSlot`.
- Drags follow the left and right button from the screen's own press and release events (the game does not keep its left-button flag while a screen is open on 26.x). `debug = true` in the `[tweaks]` section logs each press, drag, slot and end reason.
- The tweaks have their own section in the settings screen, all on by default. They switch themselves off when the Mouse Tweaks mod is installed. Other mods can opt a screen out with `BarelySortsApi.noMouseTweaks`.


## 2026.12.4 (Minecraft 26.3: Forge, NeoForge and Fabric)

- Fabric on 26.3 gets the void list and the rest of 2026.12.3. Forge and NeoForge on 26.3 are unchanged; they are rebuilt so one jar holds all three loaders.

## 2026.12.3 (all Minecraft versions: 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3, including Fabric 26.2; Fabric 26.3 stays at 2026.12.2)

- Void list: every inventory group has its own list of items that are deleted when they enter it, chosen like the locked slots. Open it from the new "Void" row in the group's settings. Add an item by clicking a slot that holds it, by clicking the panel with it on the cursor, or by dragging it out of BEI, JEI, REI or EMI; click a listed item to remove it. The panel also has a search box over every item, and recipe viewers keep their item lists off it.
- Your inventory's list stops items before they arrive: a listed item on the ground is deleted instead of picked up. Listed items that get in another way (shift-click, commands) are deleted on the next tick. Locked slots are left alone.
- A container's list works while you have that container open. Items a hopper puts in while it is closed are not deleted.
- Items match by item type; names and enchantments are not told apart. The lists are saved in `config/barelysorts-void.json`.
- ModJS: `BarelySorts.onVoid` runs before an item is voided and can cancel it; `BarelySorts.voidList` reads a player's list.
- Fabric 26.2 builds again.

## 2026.12.2 (all Minecraft versions: 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3; Fabric 26.2 stays at 2026.11.6)

- Fabric on 26.2 is not part of this release: its build cannot resolve `lwjgl-freetype 3.4.1-mojang-2.15.0.3`, which Mojang's 26.2 library list now asks for and no repository has. The 26.2 jar has Forge and NeoForge only until that is fixed.
- Menu rules: any mod, and the player, can say where the sort and settings buttons show or hide, instead of Barely Sorts keeping a fixed list. A rule matches a menu by its type id (`mymod:station`), class name (subclasses included) or a pattern with `*`, and names the groups that keep their buttons (`player`, `container`; none hides everything). Four routes, all optional: a `barelysorts.menus.json` at the root of the mod's jar (no code, no dependency), `config/barelysorts-menus.json` for the player (beats every mod), the `com.itmecasey.barelysorts.api.BarelySortsApi` class (strings only, reflection friendly), and ModJS startup scripts (`BarelySorts.menuButtons`, `BarelySorts.hideMenuButtons`). Rules apply to the buttons on the client and to whether the server allows a sort. See docs/menus.md.
- The built-in exclusions (vanilla workstations, Applied Energistics 2, the creative item picker) are now the lowest-priority rules, so a mod or the player can override them. A menu no rule matches behaves exactly as before.
- Checked in a real NeoForge 26.2 client: a chest shows buttons on both groups; a rule through the API hid them all, then kept only the player group, with the server agreeing each time; Barely Tinkered's four stations showed buttons without a rule and none with a `barelysorts.menus.json` in its jar.

## 2026.11.6 (all Minecraft versions: 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3)

- Settings live in the loader's standard config now: `config/barelysorts-client.toml`, a client config with comments and allowed values, instead of the hand-written `config/barelysorts.json`. Forge and NeoForge build it from their config spec (`ForgeConfigSpec`, `ModConfigSpec`) and reload it when the file changes; NeoForge 1.21.1 and newer also get the in-game config screen (Mods, Barely Sorts, Config). Fabric has no config system of its own, so it reads and writes the same toml layout directly. One list of keys, defaults, ranges and descriptions in common code (`SettingsSchema`) feeds every loader.
- Sections: `[player]` (`method`, `key`, `replaceAtOne`, `lockedSlots`) and `[containers]` (`method` and `key` for every container without an entry of its own, and `overrides`, one line per container kind and size written by the settings popup). All other values stay on the client; the server still only receives them with each sort request, so there is no config sync and no custom packet.
- Migration: when `barelysorts-client.toml` does not exist yet and an old `barelysorts.json` does, every old value is imported once (sort method, sort key, locked slots, tool swap, per container settings). The steps run in order: write the toml, read it back from disk and check every value, check the old file parsed cleanly, write `barelysorts.json.back` (a first line saying where and why it migrated, then the exact original bytes), check the backup, and only then remove the original `barelysorts.json`. If any step fails, or the old file is corrupt or only partly readable, the original stays exactly where it is and the reason is logged. An existing `.back` is never overwritten (`.back2`, `.back3` and so on). Invalid values fall back to the default, locked slot ids outside 0 to 4096 are clamped, unknown keys are ignored. The import only runs when the toml is missing, and one line in the game log names the old file, the backup and the toml. All five earlier releases (2026.11.1 to 2026.11.5) wrote the same file in the same shape on every loader and Minecraft version, and the tests import a fixture in that shape for each of them.

## 2026.11.4 (all Minecraft versions: 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3)

- Tooltips are always on top now. The sort and settings buttons, the settings popup, slot locks and the delete dialog used to be drawn over item tooltips. On 1.20.1 and 1.21.1 the overlay now sits just below the tooltip layer (still above item counts). On 26.x it is drawn before the game queues its tooltip: NeoForge uses the screen's Foreground event, Forge the container Foreground event, and Fabric the `afterForeground` event (26.2, 26.3) or a small mixin (26.1.2, whose Fabric API has no such event yet).
- Shift-click on a crafting result slot crafts the full stack again, in the 2x2 inventory grid, the crafting table and modded crafters. Barely Sorts took over every Shift-click, but its own quick move cannot take items out of a result slot, so the click did nothing. Output slots (result slots and any slot that refuses its own item) are now left to the game for Shift-click, Ctrl-click and Shift-drag, and the server-side quick move skips them.
- Checked in a real client (isolated desktop): before the fix the mod swallowed the Shift-click on both the 2x2 and 3x3 result; after it, 16 crafting tables or chests arrive in the inventory. Tooltip order checked in frames on NeoForge 1.21.1, Forge 1.20.1, NeoForge, Forge and Fabric 26.3/26.2 and Fabric 26.1.2.

## 2026.11.5 (all Minecraft versions: 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3)

- Optional ModJS scripting: with ModJS installed, startup and server scripts get a `BarelySorts` global. Events: `onSort` (cancellable, can change method and key), `onSorted`, `onQuickMove`, `onDelete`, `onAutofill` (cancellable). Reads: `sortMode`, `lockedSlots`, `toolSwap`. Content: `category`, `categoryOrder`, `registerSortOrder`, `useSortOrder`. Without ModJS nothing is loaded. See docs/scripting.md.
- Hints removed from the screens: the sort and settings button tooltips are now just "Sort" and "Settings", the "Click slots to lock. Esc to finish." line above a group while choosing locks is gone, the delete dialog no longer says "This cannot be undone.", and the settings row reads "Locked: N" instead of "Locked: N (choose)".
- Dev tour: `BS_TOUR_PART=extras` runs only the tooltip-order and crafting checks, and `scripts/run-tour.ps1` now starts the client through the isolated launcher.

## 2026.11.3 (Minecraft 1.20.1 only)

Fixes the 1.20.1 jar, which crashed a real game. The other four Minecraft versions are unchanged and stay at 2026.11.2.

- 1.20.1 (Forge and NeoForge): the Forge layer was built with `reobf = false`, so the jar kept Minecraft's development names. A development run hides that, but a real Forge or NeoForge 1.20.1 game only knows Forge's own names and would stop with `NoSuchFieldError` or `NoSuchMethodError`. The jar is now reobfuscated (119 Forge-name references in the class files, none before).
- Loaded in a real Forge 47.4.28 install and a real NeoForge 47.1.106 install: the mod was found, `ForgeBarelySorts` was constructed and the main menu was reached with no linkage errors.
- Releases now upload only the Minecraft versions whose modules carry the tag's version (the release and CI checks require agreement per Minecraft version instead of across all modules), so v2026.11.3 uploads the 1.20.1 jar only.

## 2026.11.2

- Forge on 1.21.1 and 26.x: ship the pack metadata. Without it the pixel font did not load on 1.21.1 (empty boxes in menus and the delete dialog) and 26.x could crash on the first block drop.
- 26.1.2, 26.2, 26.3: the delete confirmation shows each stack's count again.
- Checked with a scripted client tour on every loader and version except NeoForge 1.20.1; see the README for what has been played by hand.

## 2026.11.1

First release. One combined jar per Minecraft version (1.20.1, 1.21.1, 26.1.2, 26.2, 26.3) for Forge, NeoForge and Fabric.

- Sort any inventory group with a button, middle-click or R; rows or columns, by quantity, item name or mod name; stacks merge first.
- Per-slot locks, hotbar autofill with optional tool swap, hold-X mass delete with confirmation, and quick-move shortcuts.
- Ignores vanilla workstations, creative screens and Applied Energistics 2; works with large modded containers.
- Tested in a game client: NeoForge 1.21.1, Forge 1.20.1, NeoForge 26.1.2, NeoForge 26.3. The other loaders and versions load on a headless server but are not yet played.
