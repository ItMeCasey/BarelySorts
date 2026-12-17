# BarelySorts

[![Discord](https://img.shields.io/badge/Discord-Join-5865F2?logo=discord&logoColor=white)](https://discord.gg/Z9xYPX2Q23)

Sorts inventories with the middle mouse button or the R key. Every inventory group gets two buttons: a sort glyph that
sorts it, and a hamburger that opens its settings.

## Features

- **Sort:** middle-click a group, press R over it, or press the sort glyph.
- **Settings** (hamburger): sort method, sort by, and lock.
  - Sort method: *Rows* fills left to right, then top to bottom. *Columns* fills top to bottom, then left to right.
  - Sort by: quantity, item name, or mod name.
  - Lock: a locked group is not sorted.
- Stackable items merge into full stacks before sorting.
- The hotbar is never sorted and never moves.
- **Autofill:** when the last item in a hotbar slot is used up, the same item moves in from the main inventory.
- **Void list** (per group, in its settings): listed items are deleted when they enter that inventory. For your own
  inventory a listed item is deleted instead of picked up. A container's list works while the container is open.
  Add items from a slot, from the cursor, or by dragging from BEI, JEI, REI or EMI. Deleted items cannot be recovered.
- **Quick-move:** ctrl-click moves one item, shift-ctrl-click moves every item of that type, and holding shift and the left mouse button while dragging moves each stack you pass.

## For other mods

A mod can say where the sort and settings buttons show or hide on its own menus, with a JSON file in its jar, a small API, or ModJS. Nothing is required: a mod that does not use it is unaffected. See [docs/menus.md](docs/menus.md).

## Versions and loaders

One combined jar per Minecraft version works on Forge, NeoForge and Fabric: 1.20.1, 1.21.1, 26.1.2, 26.2 and 26.3.
On 1.20.1, NeoForge uses the Forge 1.20.1 jar. Install it on both the client and the server.

## Tested

Played by hand in a game client: NeoForge 1.21.1, Forge 1.20.1, NeoForge 26.1.2 and NeoForge 26.3.

A scripted client tour (sort button, middle-click, settings popup, slot locks, mass delete with the confirm dialog, autofill) ran on every other loader and version: Forge 1.21.1, 26.1.2, 26.2 and 26.3; NeoForge 26.2 (and 26.3 again); and Fabric on 1.20.1, 1.21.1, 26.1.2, 26.2 and 26.3. Those are not played by hand yet.

The 1.20.1 jar (2026.11.3) is reobfuscated to the names a real game uses and was loaded in real Forge 47.4.28 and NeoForge 47.1.106 installs (mod found and constructed, main menu reached); NeoForge 1.20.1 uses that same jar. Bug reports for any of them are welcome.

## Known gaps

- Middle-click and R sort the group under the mouse. R may conflict with the recipe book key in some screens.
- Vanilla crafting grids and machines, creative screens and Applied Energistics 2 screens are left alone by default; any mod or the player can change that with menu rules ([docs/menus.md](docs/menus.md)).

## Other mods

Items can be dragged from BEI, JEI, REI or EMI onto the void list. BarelySorts adds no items, blocks, recipes or entities, so
it has nothing to show in a viewer, SMWTI or Jade. See [docs/COMPATIBILITY.md](docs/COMPATIBILITY.md).

## License

MIT. See [LICENSE](LICENSE).
