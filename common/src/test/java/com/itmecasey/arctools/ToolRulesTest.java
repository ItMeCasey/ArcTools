package com.itmecasey.arctools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.itmecasey.arctools.script.ModJsBridge;
import com.itmecasey.arctools.script.ToolApi;
import com.itmecasey.arctools.script.ToolScriptEvents;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ToolRulesTest {
    @Test
    void bareToolsDoNothingExtra() {
        assertEquals(0, ToolRules.timber(Map.of()));
        assertEquals(0, ToolRules.vein(Map.of()));
        assertEquals(1.0F, ToolRules.digSpeed(Map.of()));
    }

    @Test
    void levelsAreClamped() {
        assertEquals(256, ToolRules.timber(Map.of("timber", 99)));
        assertEquals(0, ToolRules.vein(Map.of("vein", -3)));
        assertEquals(28, ToolRules.lightReach(Map.of("range", 5)));
    }

    @Test
    void efficiencyHalvesAtFive() {
        assertEquals(250, ToolRules.withEfficiency(500, Map.of("efficiency", 5)));
    }

    @Test
    void everyKindFitsTheAssemblyTable() {
        for (Kind kind : Kind.values()) {
            assertTrue(kind.slots.size() <= 12, kind.name());
        }
    }

    @Test
    void listenersFireAndReloadsReplaceThem() {
        List<Object> seen = new ArrayList<>();
        ToolApi api = new ToolApi("SERVER");
        api.on("timber", e -> seen.add(e.get("count")));
        api.on("timber", e -> {
            throw new IllegalStateException("a broken script");
        });
        assertFalse(api.on("nope", e -> { }));
        ToolScriptEvents.fire("timber", "Tester", 7);
        assertEquals(List.of(7), seen);
        ToolScriptEvents.clear("SERVER");
        ToolScriptEvents.fire("timber", "Tester", 9);
        assertEquals(List.of(7), seen);
        assertNull(api.heldTool("nobody"));
    }

    @Test
    void withoutModJsTheBridgeDoesNothing() {
        assertFalse(ModJsBridge.install());
    }
}
