package com.itmecasey.barelysorts;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The void list is text from a client, so a bad value must be skipped and never break the server. */
class VoidIdsTest {
    @Test
    void acceptsNormalIds() {
        assertTrue(VoidIds.valid("minecraft:dirt"));
        assertTrue(VoidIds.valid("some_mod:path/to-item.2"));
    }

    @Test
    void rejectsBadIds() {
        assertFalse(VoidIds.valid(null));
        assertFalse(VoidIds.valid(""));
        assertFalse(VoidIds.valid("dirt"));
        assertFalse(VoidIds.valid(":dirt"));
        assertFalse(VoidIds.valid("minecraft:"));
        assertFalse(VoidIds.valid("minecraft:dirt:x"));
        assertFalse(VoidIds.valid("Minecraft:Dirt"));
        assertFalse(VoidIds.valid("minecraft:di rt"));
        assertFalse(VoidIds.valid("a/b:c"));
        assertFalse(VoidIds.valid("minecraft:" + "x".repeat(200)));
    }

    @Test
    void parsesInOrderWithoutDuplicatesAndSkipsGarbage() {
        assertEquals(List.of("minecraft:dirt", "a:b"),
                List.copyOf(VoidIds.parse(" minecraft:dirt ,,junk,a:b,minecraft:dirt,")));
        assertTrue(VoidIds.parse("").isEmpty());
        assertTrue(VoidIds.parse(null).isEmpty());
    }

    @Test
    void capsTheListLength() {
        StringBuilder many = new StringBuilder();
        for (int i = 0; i < VoidIds.MAX_IDS + 50; i++) {
            many.append("m:i").append(i).append(',');
        }
        assertEquals(VoidIds.MAX_IDS, VoidIds.parse(many.toString()).size());
    }

    @Test
    void cleanDropsInvalidAndDuplicateIds() {
        assertEquals(List.of("a:b"), VoidIds.clean(List.of("a:b", "bad", "a:b")));
    }
}
