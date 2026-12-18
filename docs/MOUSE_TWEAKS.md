# Mouse tweaks

Barely Sorts moves items with the mouse on any inventory screen: your inventory, chests, and the creative inventory tab. Every move is an ordinary container click, so it works on any server and the locked slots and void list still apply. Crafting results and other output slots are never moved from or into by the tweaks.

## Features

| Feature | What it does |
|---|---|
| Right-drag | Hold the right button with a stack on the cursor and drag over slots. One item goes into each empty slot or slot of the same item that you cross. |
| Left-drag with an item | Hold the left button and drag over slots holding the same item. They are picked up into the cursor stack, as long as the whole slot fits under the stack limit. Works after picking a stack up and holding the button down. |
| Shift + left-drag | Hold Shift and the left button and drag. Every slot you cross is quick-moved to the other inventory. |
| Wheel | Scroll over a slot. One direction moves one item from that slot to the other inventory (into a stack of the same item first, then an empty slot); the other direction brings one item of the same kind from the other inventory into that slot. |
| Ctrl + click | Moves the clicked stack into stacks of the same item (same components) in the other inventory that have room. It never fills an empty slot, and nothing moves when the other inventory has none of that item. |
| Ctrl + Shift + click | Moves every item of that type (same item and components) from the clicked slot's inventory to the other inventory until it is full. Empty slots may be used. |

## Settings

Every setting is in the settings screen: the gear button above each inventory group opens it, and so does the mod list's Config button where the loader has one. The screen is Barely Core's, with a section for Sorting, Autofill, Tweaks and Display. Changes are saved at once in `config/barelysorts.toml`.

Section `tweaks` (all on by default):

| Option | Values | Meaning |
|---|---|---|
| `enabled` | true / false | Master switch for the whole section. |
| `rmbTweak` | true / false | Right-drag. |
| `lmbTweakWithItem` | true / false | Left-drag with an item. |
| `lmbTweakWithoutItem` | true / false | Shift + left-drag. |
| `wheelTweak` | true / false | Wheel. |
| `ctrlClickRestock` | true / false | Ctrl + click. |
| `ctrlShiftClickMoveAll` | true / false | Ctrl + Shift + click. |
| `wheelScrollDirection` | NORMAL, INVERTED, POSITION_AWARE, POSITION_AWARE_INVERTED | NORMAL: scroll down moves items out, up brings them in. INVERTED: the reverse. POSITION_AWARE: scrolling down moves items down the screen and up moves them up. POSITION_AWARE_INVERTED: the reverse of that. |
| `wheelSearchOrder` | FIRST_TO_LAST, LAST_TO_FIRST | The order slots are searched for a stack to take from or a place to put an item. |
| `scrollItemScaling` | ALWAYS_ONE, PROPORTIONAL | ALWAYS_ONE: one item per wheel event. PROPORTIONAL: as many items as the scroll amount. |
| `debug` | true / false | Off by default. Writes one log line per press, drag start, slot handled and drag end. |

Other sections: `sorting` (`inventoryMethod`, `inventoryKey`, `containerMethod`, `containerKey`), `autofill` (`swapToolAtOneDurability`) and `display` (`sortButton`, `groupMenuButton`, `settingsButton`). Locked slots and per container sort choices are not settings; they are kept in `config/barelysorts-locks.json`. An older `barelysorts-client.toml` is imported once and renamed to `.back`.

## In game

The group menu (the button on the right) keeps the per group choices: sort method and key for this container, locked slots, and the void list.

## Screens

- Recipe viewers (BEI, JEI, REI, EMI): the tweaks act only when the pointer is over a slot of the open container, so the viewers' item lists, bookmarks and drags are untouched.
- Menus with their own click handling (a menu that overrides `clicked`, such as a storage terminal or a crafting station) are found automatically. On them only the player's own inventory slots take part. Result, grid, item-list and ghost slots are never moved from or into, and nothing is sent to them as a pick-up click. Shift + left-drag and Ctrl + Shift + click still send each stack from your inventory to the menu's own quick-move. The wheel and Ctrl + click do nothing there unless the menu's slots opt in.
- Barely Storage and Barely Crafting follow that rule. Their real screens have not been tried in game with the tweaks.

## For other mods

- `BarelySortsApi.tweakRole(slotClass, role)` (plain strings, call on the client) or a `Slot` that implements `TweakSlot` sets what a slot is: `NORMAL`, `OUTPUT`, `VIEW`, `GHOST` or `SKIP`. `NORMAL` slots on a menu with its own clicks get every tweak; the other roles are always left alone, on any menu.
- `BarelySortsApi.noMouseTweaks(match)` turns the tweaks off for a whole screen. The match is a menu type id, a screen or menu class name, or a pattern with a leading or trailing `*`.
