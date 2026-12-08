package com.itmecasey.barelysorts.menus;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Logger;

/**
 * Which inventory groups of a menu get sort and settings buttons (and may be sorted). No Minecraft types in here, so
 * the decision is unit tested directly; {@code Sorter} feeds it a menu's class names and menu type id.
 *
 * <p>A rule has a {@code match} and the list of groups that stay on ({@link #PLAYER}, {@link #CONTAINER}). An empty list
 * hides every button for that menu. A menu no rule matches keeps both groups, which is how Barely Sorts behaved before
 * rules existed.
 *
 * <p>Match forms:
 * <ul>
 *   <li>a menu type id, always with a colon: {@code mymod:station} (a trailing {@code *} is a prefix: {@code mymod:*});</li>
 *   <li>a full class name: {@code com.example.StationMenu}, or a prefix with a trailing {@code *}: {@code appeng.*};</li>
 *   <li>a simple class name: {@code StationMenu};</li>
 *   <li>a suffix with a leading {@code *}: {@code *ItemPickerMenu}.</li>
 * </ul>
 * A class match also covers every subclass, so one rule for a mod's base menu covers all its menus.
 *
 * <p>When several rules match, the one from the higher source wins ({@link Source#CONFIG} over {@link Source#MOD}
 * over {@link Source#BUILTIN}); within one source the rule added last wins.
 */
public final class MenuRules {
    private static final Logger LOG = Logger.getLogger("barelysorts");

    /** The player's main inventory. */
    public static final String PLAYER = "player";
    /** The menu's own storage slots. */
    public static final String CONTAINER = "container";

    /** Where a rule came from. A higher source overrides a lower one. */
    public enum Source {
        BUILTIN, MOD, CONFIG
    }

    /** One rule. {@code owner} lets scripts replace only what they registered. */
    public record Rule(Source source, String owner, String match, Set<String> show, long order) {
    }

    private static final List<Rule> RULES = new CopyOnWriteArrayList<>();
    private static final ConcurrentHashMap<String, Set<String>> CACHE = new ConcurrentHashMap<>();
    private static long counter;

    static {
        // What Barely Sorts always left alone: crafting grids, furnaces, the anvil and the rest of the vanilla
        // workstations, Applied Energistics 2 terminals (a virtual network grid) and the creative item picker.
        for (String name : new String[] {
                "CraftingMenu", "AbstractFurnaceMenu", "AnvilMenu", "StonecutterMenu", "GrindstoneMenu",
                "EnchantmentMenu", "BrewingStandMenu", "LoomMenu", "CartographyTableMenu", "SmithingMenu",
                "MerchantMenu", "BeaconMenu", "appeng.*", "*ItemPickerMenu"}) {
            add(Source.BUILTIN, "barelysorts", name, List.of());
        }
    }

    private MenuRules() {
    }

    /** Adds a rule. {@code show} holds {@link #PLAYER} and {@link #CONTAINER}; empty hides every button. */
    public static synchronized void add(Source source, String owner, String match, Collection<String> show) {
        String pattern = match == null ? "" : match.strip();
        if (pattern.isEmpty()) {
            LOG.warning("Barely Sorts: a menu rule without a match was ignored");
            return;
        }
        Set<String> groups = new LinkedHashSet<>();
        for (String group : show) {
            String name = group == null ? "" : group.strip().toLowerCase(Locale.ROOT);
            if (name.equals(PLAYER) || name.equals(CONTAINER)) {
                groups.add(name);
            } else {
                LOG.warning("Barely Sorts: menu rule '" + pattern + "' names an unknown group '" + group
                        + "' (use 'player' or 'container'); the group was ignored");
            }
        }
        RULES.add(new Rule(source, owner, pattern, Set.copyOf(groups), ++counter));
        CACHE.clear();
    }

    /** Drops every rule an owner added; loading that owner's scripts again calls this first. */
    public static synchronized void clearOwner(String owner) {
        if (RULES.removeIf(rule -> rule.source() != Source.BUILTIN && rule.owner().equals(owner))) {
            CACHE.clear();
        }
    }

    /** Drops every rule that did not come from Barely Sorts itself, and forgets what was loaded from files. */
    public static synchronized void reset() {
        RULES.removeIf(rule -> rule.source() != Source.BUILTIN);
        CACHE.clear();
    }

    /** The rules now in force, lowest source first; for logs and tests. */
    public static List<Rule> rules() {
        return new ArrayList<>(RULES);
    }

    /**
     * The groups that show buttons for a menu.
     *
     * @param classNames full class names of the menu, its class first, then each superclass
     * @param typeId     the menu type's registry id, or null when the menu has none (creative screens)
     */
    public static Set<String> shown(List<String> classNames, String typeId) {
        String key = String.join(",", classNames) + "|" + typeId;
        return CACHE.computeIfAbsent(key, k -> resolve(classNames, typeId));
    }

    public static boolean allows(List<String> classNames, String typeId, String group) {
        return shown(classNames, typeId).contains(group);
    }

    public static boolean anyShown(List<String> classNames, String typeId) {
        return !shown(classNames, typeId).isEmpty();
    }

    private static Set<String> resolve(List<String> classNames, String typeId) {
        Rule best = null;
        for (Rule rule : RULES) {
            if (matches(rule.match(), classNames, typeId)
                    && (best == null || rule.source().compareTo(best.source()) > 0
                    || (rule.source() == best.source() && rule.order() > best.order()))) {
                best = rule;
            }
        }
        return best == null ? Set.of(PLAYER, CONTAINER) : best.show();
    }

    static boolean matches(String match, List<String> classNames, String typeId) {
        if (match.indexOf(':') >= 0) {
            return typeId != null && text(match, typeId);
        }
        if (match.startsWith("*") || match.endsWith("*") || match.indexOf('.') >= 0) {
            for (String name : classNames) {
                if (text(match, name)) {
                    return true;
                }
            }
            return false;
        }
        for (String name : classNames) {
            int cut = Math.max(name.lastIndexOf('.'), name.lastIndexOf('$'));
            if (name.substring(cut + 1).equals(match)) {
                return true;
            }
        }
        return false;
    }

    /** Exact text, a prefix when the pattern ends in {@code *}, or a suffix when it starts with one. */
    private static boolean text(String pattern, String value) {
        if (pattern.startsWith("*") && pattern.length() > 1) {
            return value.endsWith(pattern.substring(1));
        }
        if (pattern.endsWith("*")) {
            return value.startsWith(pattern.substring(0, pattern.length() - 1));
        }
        return value.equals(pattern);
    }
}
