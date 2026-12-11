package com.itmecasey.barelysorts;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.barelysorts.script.SortScripts;
import com.itmecasey.barelysorts.script.VoidEvent;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class VoidScriptTest {
    @AfterEach
    void reset() {
        SortScripts.clearAll();
    }

    @Test
    void voidingGoesAheadWithoutScripts() {
        assertTrue(SortScripts.fireVoid("Alex", UUID.randomUUID(), "player", null));
    }

    @Test
    void aScriptCanKeepTheItem() {
        SortScripts.onVoid("server", VoidEvent::cancel);
        assertTrue(SortScripts.anyHandlers());
        assertFalse(SortScripts.fireVoid("Alex", UUID.randomUUID(), "container", null));
    }
}
