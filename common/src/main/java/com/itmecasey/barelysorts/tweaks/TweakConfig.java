package com.itmecasey.barelysorts.tweaks;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The mouse tweak settings, all on by default. Loaded from the client config. */
public record TweakConfig(boolean enabled, boolean rmbTweak, boolean lmbTweakWithItem, boolean lmbTweakWithoutItem,
                          boolean wheelTweak, boolean ctrlClickRestock, boolean ctrlShiftClickMoveAll,
                          WheelDirection wheelScrollDirection, SearchOrder wheelSearchOrder,
                          ItemScaling scrollItemScaling) {
    public static final String SECTION = "tweaks";
    public static final String ENABLED = "enabled";
    public static final String RMB = "rmbTweak";
    public static final String LMB_WITH_ITEM = "lmbTweakWithItem";
    public static final String LMB_WITHOUT_ITEM = "lmbTweakWithoutItem";
    public static final String WHEEL = "wheelTweak";
    public static final String CTRL_CLICK = "ctrlClickRestock";
    public static final String CTRL_SHIFT_CLICK = "ctrlShiftClickMoveAll";
    public static final String DIRECTION = "wheelScrollDirection";
    public static final String ORDER = "wheelSearchOrder";
    public static final String SCALING = "scrollItemScaling";
    public static final String DEBUG = "debug";
    public static final String DEBUG_COMMENT = "Write one log line per click, drag start, slot handled and drag end";

    // Not List.of: the config libraries ask these lists whether they contain null.
    public static final List<String> DIRECTIONS = Collections.unmodifiableList(Arrays.asList(
            "NORMAL", "INVERTED", "POSITION_AWARE", "POSITION_AWARE_INVERTED"));
    public static final List<String> ORDERS = Collections.unmodifiableList(Arrays.asList(
            "FIRST_TO_LAST", "LAST_TO_FIRST"));
    public static final List<String> SCALINGS = Collections.unmodifiableList(Arrays.asList(
            "ALWAYS_ONE", "PROPORTIONAL"));

    public static final String SECTION_COMMENT = "Mouse tweaks: drag to spread or gather items, scroll to move items, and the Ctrl clicks";
    public static final String ENABLED_COMMENT = "Master switch for everything in this section";
    public static final String RMB_COMMENT = "Hold the right button with a stack on the cursor and drag: one item into each slot crossed";
    public static final String LMB_WITH_ITEM_COMMENT = "Hold the left button with a stack on the cursor and drag over the same item: picks it up";
    public static final String LMB_WITHOUT_ITEM_COMMENT = "Hold Shift and the left button and drag: every slot crossed is quick-moved";
    public static final String WHEEL_COMMENT = "Scroll over a slot to move one item to or from the other inventory";
    public static final String CTRL_CLICK_COMMENT = "Ctrl+click moves the stack only into stacks of the same item the other inventory already has";
    public static final String CTRL_SHIFT_CLICK_COMMENT = "Ctrl+Shift+click moves every item of that type to the other inventory";
    public static final String DIRECTION_COMMENT = "Wheel direction: NORMAL, INVERTED, POSITION_AWARE or POSITION_AWARE_INVERTED";
    public static final String ORDER_COMMENT = "Wheel search order: FIRST_TO_LAST or LAST_TO_FIRST";
    public static final String SCALING_COMMENT = "Items per wheel notch: ALWAYS_ONE or PROPORTIONAL";

    public static TweakConfig defaults() {
        return new TweakConfig(true, true, true, true, true, true, true,
                WheelDirection.NORMAL, SearchOrder.FIRST_TO_LAST, ItemScaling.PROPORTIONAL);
    }

    /** Built from config values; unknown names fall back to the defaults. */
    public static TweakConfig of(boolean enabled, boolean rmb, boolean lmbWith, boolean lmbWithout, boolean wheel,
                                 boolean ctrl, boolean ctrlShift, String direction, String order, String scaling) {
        return new TweakConfig(enabled, rmb, lmbWith, lmbWithout, wheel, ctrl, ctrlShift,
                WheelDirection.parse(direction), SearchOrder.parse(order), ItemScaling.parse(scaling));
    }
}
