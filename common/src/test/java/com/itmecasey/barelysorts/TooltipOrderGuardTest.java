package com.itmecasey.barelysorts;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Item tooltips must be drawn above the sort buttons, popup, locks and delete dialog. This broke once (fixed in
 * 2026.11.4), so these checks read the loader layers' source and fail if the overlay hook moves back to a spot that
 * runs after the game queues or draws its tooltip. The real picture is checked by the dev tour
 * (scripts/run-tour.ps1 with BS_TOUR_PART=extras, frames named chest_tooltip_over_buttons).
 */
class TooltipOrderGuardTest {
    private static Path root() {
        Path p = Path.of("").toAbsolutePath();
        while (p != null && !Files.isDirectory(p.resolve("version-26.3"))) {
            p = p.getParent();
        }
        return p;
    }

    private static String read(Path p) throws IOException {
        return Files.readString(p);
    }

    private static List<Path> javaFiles(String layer) throws IOException {
        Path src = root().resolve(layer).resolve("src/main/java");
        try (Stream<Path> s = Files.walk(src)) {
            return s.filter(f -> f.toString().endsWith(".java")).toList();
        }
    }

    private static boolean anyContains(String layer, String text) throws IOException {
        for (Path f : javaFiles(layer)) {
            if (read(f).contains(text)) {
                return true;
            }
        }
        return false;
    }

    @Test
    void overlayHeightStaysBelowTheTooltipLayer() throws IOException {
        String src = read(root().resolve(
                "common/src/main/java/com/itmecasey/barelysorts/client/ScreenActions.java"));
        Matcher m = Pattern.compile("OVERLAY_Z\\s*=\\s*(\\d+)f").matcher(src);
        assertTrue(m.find(), "OVERLAY_Z not found");
        int z = Integer.parseInt(m.group(1));
        assertTrue(z < 400, "overlay z " + z + " must stay below the tooltip z of 400");
        assertTrue(z > 350, "overlay z " + z + " must stay above item counts (about 350)");
    }

    @Test
    void version26LayersDrawBeforeTheGameQueuesItsTooltip() throws IOException {
        for (String mc : List.of("26.1.2", "26.2", "26.3")) {
            assertTrue(anyContains("neoforge-" + mc, "ScreenEvent.Render.Foreground"), "neoforge-" + mc);
            assertFalse(anyContains("neoforge-" + mc, "ScreenEvent.Render.Post"), "neoforge-" + mc + " uses Post");
            assertTrue(anyContains("forge-" + mc, "ContainerScreenEvent.Render.Foreground"), "forge-" + mc);
            assertFalse(anyContains("forge-" + mc, "ScreenEvent.Render.Post"), "forge-" + mc + " uses Post");
        }
        for (String mc : List.of("26.2", "26.3")) {
            assertTrue(anyContains("fabric-" + mc, "ScreenEvents.afterForeground"), "fabric-" + mc);
            assertFalse(anyContains("fabric-" + mc, "ScreenEvents.afterRender"), "fabric-" + mc);
            assertFalse(anyContains("fabric-" + mc, "ScreenEvents.afterExtract"), "fabric-" + mc);
        }
        assertTrue(anyContains("fabric-26.1.2", "ContainerScreenMixin"), "fabric-26.1.2 mixin");
        assertFalse(anyContains("fabric-26.1.2", "ScreenEvents.afterRender"), "fabric-26.1.2");
    }

    @Test
    void olderLayersRelyOnTheOverlayHeight() throws IOException {
        // 1.20.1 and 1.21.1 draw after the screen with the overlay lifted to OVERLAY_Z. Each layer must still go
        // through ScreenActions.render so that lift applies.
        for (String layer : List.of("neoforge-1.21.1", "forge-1.21.1", "forge-1.20.1", "fabric-1.21.1",
                "fabric-1.20.1")) {
            assertTrue(anyContains(layer, "ScreenActions.render("), layer);
        }
    }

    @Test
    void everyLayerDrawsTheOverlayWithTheSharedLift() throws IOException {
        String src = read(root().resolve(
                "common/src/main/java/com/itmecasey/barelysorts/client/ScreenActions.java"));
        assertEquals(1, src.split("graphics\\.lift\\(OVERLAY_Z\\)", -1).length - 1);
    }
}
