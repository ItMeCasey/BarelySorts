# Compatibility with viewers and info mods

BarelySorts adds no items, blocks, fluids, recipes or entities, so it has no pages to add to a viewer or overlay. The
one integration is the void list: items dragged out of a viewer's item list drop onto its panel. All of it is optional;
nothing is needed when no viewer is installed.

Drag onto the void list, by build ("none" means that viewer has no build for it):

| Viewer | NeoForge 1.20.1 | Forge 1.20.1 | Fabric 1.20.1 | NeoForge 1.21.1 | Forge 1.21.1 | Fabric 1.21.1 | NeoForge 26.x | Forge 26.x | Fabric 26.x |
|---|---|---|---|---|---|---|---|---|---|
| JEI | yes | yes | yes | yes | yes | yes | yes | none | yes |
| REI | yes | yes | yes | yes | none | yes | yes | none | yes |
| EMI | yes | yes | yes | yes | none | yes | none | none | none |
| BEI | yes | yes | none | yes | yes | none | yes | yes | none |

BEI runs the same plugin as JEI (its JEI-plugin bridge passes drags to ghost-ingredient handlers), so it needs no code of
its own. On Forge 26.x the plugin is there for BEI, as JEI has no build for it. Drags were tried in a client on NeoForge: BEI on 26.3, JEI and EMI on 1.21.1 (JEI also on 26.3), REI on 1.21.1 and 26.3. The viewers on Forge and Fabric were not tried. Forge 1.21.1 is built on GitHub only (ForgeGradle crashes on the development PC).

## Other mods' menus (menu rules)

Any mod, and the player, can say where the sort and settings buttons show or hide on a menu: a `barelysorts.menus.json` in the mod's jar, `config/barelysorts-menus.json`, the `BarelySortsApi` class, or ModJS. No dependency is needed and nothing changes for a mod that does not use it. Format, match forms and examples: [menus.md](menus.md). Barely Sorts' own exclusions (vanilla workstations, Applied Energistics 2, the creative item picker) are rules of the lowest priority and can be overridden the same way.

## What was checked instead

Apart from the void list drag, the only way sorting touches a viewer is the keyboard and mouse. The sort key (R) and middle-click act only when the
mouse is over an inventory group the mod sorts; anywhere else, including a viewer's item list, the input is passed on
untouched. Viewer recipe transfers and item cheating are not intercepted. This was confirmed by reading the code; it has not
been client-tested with a viewer installed. Players can rebind the sort key in Controls if R clashes with a viewer
shortcut over their inventory.

## Client check per layer (2026-11-05)

"Tour" is the scripted dev client in `common/src/devtest` (run with `scripts/run-tour.ps1 <layer>`): sort button, middle-click,
settings popup, slot lock selection, locks holding during a sort, chest sort, hold-X mass delete with the confirm dialog, and
autofill from locked and from unlocked slots, with frames read for every layer. Key frames are in `docs/frames`.

| Layer | Result |
|---|---|
| NeoForge 1.21.1, Forge 1.20.1, NeoForge 26.1.2, NeoForge 26.3 | Played by hand (Casey) |
| NeoForge 26.2, NeoForge 26.3 | Tour passed |
| Forge 1.21.1 | Tour passed (after adding pack.mcmeta: the font drew as boxes without it) |
| Forge 26.1.2, 26.2, 26.3 | Tour passed (after adding pack.mcmeta: Forge crashed on the first block drop without it) |
| Fabric 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3 | Tour passed (Fabric 26.3 on 2026-12-11: the dev client crashed in the PC's audio system, with and without the void list; it passes with OpenAL's dummy output, which the tour now uses) |
| NeoForge 1.20.1 | Combined 1.20.1 jar (2026.11.3) loaded in a real NeoForge 47.1.106 install and a real Forge 47.4.28 install (mod found, constructed, main menu reached); no tour |
| Forge 1.20.1 | Played by hand; not re-run with the tour |
