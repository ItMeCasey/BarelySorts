# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-17
Summary: The void list is released as beta on every Minecraft version; the 2026.12.3 file for 1.20.1 still needs its NeoForge tag on CurseForge.
Spend: none

## Foundation
- [x] Plan and decisions written (PLAN.md) (w:2)
- [x] Repository scaffold with Gradle wrappers (w:2)
- [x] Shared common code layout (common/ plus version-<mc>/) (w:1)
- [x] Forge and NeoForge build files for 1.20.1 (Forge jar), 1.21.1, 26.1.2, 26.2, 26.3 (w:4)
- [x] Combined jar per Minecraft version (scripts/combine_jars.py) (w:3)
- [x] 1.20.1 jar reobfuscated to Forge's names so it works in a real game (119 SRG references, was 0); release and CI gate per Minecraft version; mod_version 2026.11.3 on the 1.20.1 modules (w:3)
- [x] Release 2026.11.3: tag v2026.11.3 uploaded only the 1.20.1 jar (released 2026-11-09, wiki deployed) (w:1)
- [x] Fabric target for all five versions (w:4)

## Sorting
- [x] Sort logic: rows and columns, quantity, name and mod sort, stack merging (w:3)
- [x] Hotbar excluded from sorting (w:1)
- [x] Per-slot locks, chosen by the player (w:2)
- [x] Autofill from main inventory, tool swap at 1 durability or when broken (w:3)
- [x] Middle-click and R key sort, rebindable (w:2)
- [x] Compatibility: largest-container detection, vanilla workstations and AE2 ignored (w:2)

## Interface
- [x] Sort glyph and settings (hamburger) buttons on each inventory group (w:3)
- [x] Settings popup: sort method, sort by, locked slots, tool swap (w:3)
- [x] Quick-move extras: ctrl-click, ctrl+shift-click, shift-click stack, shift-drag (w:3)
- [x] Hold X to mark slots and delete with a confirm dialog (w:3)
- [x] 2026.11.4: buttons, popup and locks draw below item tooltips on every loader and version; verified in frames (w:2)
- [x] 2026.11.5: optional ModJS scripting (BarelySorts global: sort, quick-move, delete, autofill events, reads, categories and sort orders; docs/scripting.md and wiki page) (w:3)
- [x] 2026.11.6: client config is config/barelysorts-client.toml (NeoForge ModConfigSpec with config screen, Forge ForgeConfigSpec, Fabric same toml layout); one schema in common; old barelysorts.json imported once and moved to .back; unit tests with a fixture per released version; run on NeoForge 26.3 and Forge 26.2 clients (w:4)
- [x] Tooltip-over-buttons regression guard: dev tour hovers a top-row slot so the tooltip spans the buttons (frames chest_tooltip_over_buttons) and TooltipOrderGuardTest checks every layer's draw hook; tooltip on top in the dev client on 14 layers, regression report from Casey not yet reproduced (w:1)
- [x] 2026.11.5: hints removed (button tooltips are plain names, lock-selection caption, delete-dialog warning, "(choose)") (w:1)
- [x] 2026.11.4: Shift-click on crafting result slots (2x2, 3x3, modded) is left to the game and crafts the full stack; reproduced and verified in a client (w:2)

## Menu rules (2026.12.2)
- [x] Rules class with no Minecraft types (match by menu type id or class, groups player/container, built-in exclusions as lowest-priority rules) and 13 unit tests (w:2)
- [x] Four declaration routes: barelysorts.menus.json in a mod jar, config/barelysorts-menus.json, BarelySortsApi (strings only), ModJS startup scripts (w:3)
- [x] Sorter and button drawing use the rules; hardcoded BaseStationMenu hot-fix removed (w:1)
- [x] Docs: docs/menus.md (wiki page text), README, COMPATIBILITY, scripting.md, CHANGELOG (w:1)
- [x] Real NeoForge 26.2 client run: API rule hides and limits the buttons on a chest with the server agreeing; Barely Tinkered stations show buttons without a rule and none with the jar file (w:2)
- [~] Unit tests pass (13 new); compiled on NeoForge 1.21.1, 26.1.2, 26.2, 26.3, Forge 1.20.1 and Fabric 1.21.1 (all share the same common code); the other layers not built, and the jar-file route not yet seen in a Forge or Fabric client (w:2)
- [x] Wiki page "Menu rules" and the scripting page deployed to itmecasey.com/wiki/barelysorts (2026-12-08) (w:1)
- [x] Release 2026.12.2 without Fabric 26.2 (v2026.12.2 GitHub pre-release; five jars uploaded to CurseForge as beta, file ids 10133221 onward, 2026-12-08; fabric-26.2 stays at 2026.11.6) (w:1)
- [ ] Fix the Fabric 26.2 build, then release it (w:2)

## Void list (2026.12.3)
- [x] Per-group void lists saved in config/barelysorts-void.json; server deletes listed items; 5 unit tests (w:3)
- [x] Listed items are deleted before pickup (pickup event on Forge and NeoForge, start-of-tick sweep on Fabric) (w:2)
- [x] "Void" settings row and item panel: add from a slot or the cursor, remove, clear, paging, item search (w:2)
- [x] Drag from JEI, REI, EMI and BEI (through its JEI bridge) onto the panel, and viewer lists kept off it: tried in game on NeoForge, not on Forge or Fabric (w:3)
- [x] ModJS: onVoid event and voidList read (w:2)
- [x] Fabric 26.2 builds again (Loom 1.17) (w:1)
- [~] Forge 1.21.1: builds on GitHub; ForgeGradle's recompile step crashes on this PC only (w:1)
- [x] Void list checked by the client tour (BS_TOUR_PART=void) on 13 builds; viewer drags on NeoForge (w:3)
- [x] Fabric 26.3 client crash traced to this PC's audio (OpenAL, output held by another program); void and sorting tours pass with a dummy audio output (w:2)
- [x] Release the 26.3 jar with Fabric included: v2026.12.4 GitHub pre-release and CurseForge beta file 10220370, 2026-12-11 (w:1)
- [x] Release 2026.12.3 (v2026.12.3 GitHub pre-release; five jars uploaded to CurseForge as beta, file ids 10218483 to 10218488, 2026-12-11) (w:1)
- [x] CurseForge lists the 2026.12.3 and 2026.12.4 files (checked 2026-12-11) (w:1)
- [x] Upload script tags NeoForge on 1.20.1 files from the Forge build (w:1)
- [ ] Casey: tick NeoForge on the 2026.12.3 file for 1.20.1 in CurseForge's Files tab (w:1)
- [x] Wiki deployed with the Void list page (w:1)

## Testing and release
- [x] Unit tests for the shared logic (w:2)
- [x] Headless dedicated-server load on every layer (w:3)
- [x] Client testing: played by hand on four layers; scripted client tour passed on Forge 1.21.1/26.1.2/26.2/26.3, NeoForge 26.2, Fabric all five versions; the 1.20.1 combined jar loaded in real Forge 47.4.28 and NeoForge 47.1.106 installs (w:4)
- [x] Dev-only client tour (common/src/devtest, scripts/run-tour.ps1) with frames in docs/frames (w:2)
- [x] Release 2026.11.2: tagged, five files uploaded to CurseForge (ids 9469282-9469286), wiki deployed (w:2)
- [x] GitHub repository (public, ItMeCasey/BarelySorts) (w:2)
- [x] GitHub CI workflow: build all layers, test, combine jars (w:2)
- [~] CI builds and releases only the modules a change affects (.github/scripts/plan_matrix.py with unit tests; committed locally, not yet run on GitHub) (w:2)
- [x] Release workflow and CurseForge upload script (publish off by default) (w:2)
- [x] CurseForge project created (id 1784568); 2026.11.1 released, all five files approved (w:2)

## Documentation and branding
- [x] README, CHANGELOG, LICENSE and CurseForge description match the tested state (w:1)
- [x] Branding: icon, banners, CurseForge description and listing kit (w:2)
- [x] Compatibility standard: no content to show in viewers or overlays; viewer drag onto the void list is the one integration (docs/COMPATIBILITY.md) (w:1)
- [x] Wiki (9 pages) written, deployed and checked live at itmecasey.com/wiki/barelysorts (w:2)

## Mouse tweaks (unreleased, every build)
- [x] Plan written and approved (docs/MOUSE_TWEAKS_PLAN.md) (w:1)
- [x] Pure tweak logic in common with unit tests: drag path, distribute, gather, shift quick move, wheel (direction, search order, scaling), Ctrl+click restock with and without a match, Ctrl+Shift+click move all, output slots, locks, full target, self-off, opt-out, toml section; 123 common tests pass (w:4)
- [x] Click glue for 1.20.1, 1.21.1, 26.1.2, 26.2 and 26.3 (found by parameter types, so it works in shipped and development names); per-version button numbering handled by constants (w:4)
- [x] Wiring for Forge, NeoForge and Fabric on every version that has the loader: events, scroll, config section `tweaks` in the loader's own config (Fabric writes the same section), opt-out API (w:4)
- [x] Settings popup rows: Mouse tweaks on/off and Wheel direction (w:1)
- [x] All 14 loader builds compile (Forge 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3; NeoForge 1.21.1, 26.1.2, 26.2, 26.3; Fabric 1.20.1, 1.21.1, 26.1.2, 26.2, 26.3) (w:3)
- [x] Headless client tour part `tweaks` (21 checks, drives every feature through the handlers) passes with 0 failures on Forge 26.3, NeoForge 26.3, NeoForge 1.21.1, Forge 1.20.1, NeoForge 26.1.2, NeoForge 26.2, Fabric 26.3 and Fabric 1.21.1 (w:3)
- [~] Not client-run: Forge 1.21.1, 26.1.2, 26.2; Fabric 1.20.1, 26.1.2, 26.2 (they compile and share the glue and wiring of a run build) (w:1)
- [x] Docs: docs/MOUSE_TWEAKS.md and CHANGELOG (w:1)
- [~] Viewer and mod screens: viewers act outside the slots so the tweaks do not touch them (by reading, not tried with a viewer installed); Barely Storage and Barely Crafting start opted out; Thorough Chests uses plain slots (not tried) (w:2)
- [ ] Casey plays it with a real mouse and keyboard (w:2)
