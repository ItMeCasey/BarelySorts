# Menu rules: where the buttons show

Barely Sorts puts a sort button and a settings button on the player's inventory and on a menu's storage slots. Some menus are not storage: crafting stations, part pickers, machines with input and output slots. A menu rule tells Barely Sorts what to do with a menu. A mod can declare rules in a JSON file, call a small API, or use ModJS; the player can add their own file. A mod that does none of this is unaffected, and Barely Sorts runs the same without any mod that uses rules.

Rules work on every loader and Minecraft version Barely Sorts supports. Rules apply on both sides: the client draws the buttons, the server decides whether a sort is allowed.

## What a rule says

A rule has a `match` and the groups that keep their buttons.

| Group | Slots |
|---|---|
| `player` | the player's main inventory (the hotbar is never sorted) |
| `container` | the menu's own storage slots |

- `[]` (no groups): no buttons on that menu, and the server refuses to sort it.
- `["player"]` or `["container"]`: buttons only on that group.
- Both groups: buttons everywhere, even on a menu Barely Sorts normally leaves alone.

A menu no rule matches keeps buttons on both groups, as before. Barely Sorts' own exclusions (vanilla crafting grids, furnaces, the anvil and the other vanilla workstations, Applied Energistics 2 terminals, the creative item picker) are rules of the lowest priority, so any rule from a mod or the player overrides them.

### Match forms

| Form | Example | Matches |
|---|---|---|
| menu type id (has a colon) | `mymod:station` | that registered menu type |
| menu type prefix | `mymod:*` | every menu type of the mod |
| full class name | `com.example.mymod.menu.StationMenu` | that class and every subclass |
| simple class name | `StationMenu` | any class with exactly that name, and its subclasses |
| class prefix | `com.example.mymod.*` | every class in that package |
| class suffix | `*StationMenu` | every class whose name ends that way |

Matching a base class covers all its subclasses, so one rule for a mod's base menu covers all its menus.

### Which rule wins

When several rules match a menu: the player's config file beats a mod, and a mod beats Barely Sorts' own exclusions. Between two rules from the same place, the one added last wins.

## Route 1: a JSON file in the mod's jar (no code, no dependency)

Put `barelysorts.menus.json` at the root of the mod's jar (in `src/main/resources`):

```json
{
  "menus": [
    { "match": "com.example.mymod.menu.StationMenu", "show": [] },
    { "match": "mymod:crate", "show": ["container"] },
    { "match": "mymod:backpack" }
  ]
}
```

Leaving `show` out means both groups. The file is read once, when the first menu opens, after every mod has loaded. A bad entry is logged in one line and skipped.

## Route 2: the player's config file

`config/barelysorts-menus.json`, the same format. It beats every mod. It is read when the game starts.

## Route 3: the Java API

For code that wants to decide at runtime. Everything takes strings, so a mod can call it by reflection with no compile dependency. Call it during mod setup on both the client and the server.

```java
import com.itmecasey.barelysorts.api.BarelySortsApi;

BarelySortsApi.hide("com.example.mymod.menu.StationMenu");   // no buttons
BarelySortsApi.showOnly("mymod:crate", "container");         // only the storage group
BarelySortsApi.showAll("mymod:backpack");                    // buttons everywhere, overriding the built-in exclusions
BarelySortsApi.menu("mymod:crate", "player,container");      // the same, groups in one comma separated string
```

Without a compile dependency:

```java
try {
    Class.forName("com.itmecasey.barelysorts.api.BarelySortsApi")
            .getMethod("hide", String.class).invoke(null, "com.example.mymod.menu.StationMenu");
} catch (ReflectiveOperationException | LinkageError ignored) {
    // Barely Sorts is not installed.
}
```

Rules are looked up when a menu opens, so the order mods load in does not matter.

## Route 4: ModJS

With ModJS installed, startup scripts get two more calls on the `BarelySorts` global (see [scripting.md](scripting.md)). Use startup scripts: they run on the client, which draws the buttons, and on the server, which allows the sort.

```js
// startup_scripts/sorting.js
BarelySorts.hideMenuButtons('com.example.mymod.menu.StationMenu')
BarelySorts.menuButtons('mymod:crate', ['container'])
```

Loading the scripts again (`/modjs reload`) replaces what they registered.

## Example: Barely Tinkered

Barely Tinkered's four stations (Forging Anvil, Sewing Machine, Part Bench, Assembly Table) all extend `com.itmecasey.barelytinkered.menu.BaseStationMenu`, so one file in the Barely Tinkered jar covers them. `src/main/resources/barelysorts.menus.json`:

```json
{ "menus": [ { "match": "com.itmecasey.barelytinkered.menu.BaseStationMenu", "show": [] } ] }
```
