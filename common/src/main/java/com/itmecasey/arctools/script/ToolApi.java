package com.itmecasey.arctools.script;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** The {@code ArcTools} global for scripts. */
public final class ToolApi {
    /** Reads the running world; the mod sets one while a server runs. */
    public interface Reader {
        Map<String, Object> heldTool(String player);
    }

    private static volatile Reader reader;
    private final String type;

    public ToolApi(String type) {
        this.type = type;
    }

    public static void read(Reader with) {
        reader = with;
    }

    /** Calls {@code fn} with {@code {event, player, count}}; false if there is no such event. */
    public boolean on(String event, Consumer<Map<String, Object>> fn) {
        return ToolScriptEvents.on(type, event, fn);
    }

    public List<String> events() {
        return ToolScriptEvents.NAMES;
    }

    public void clearListeners() {
        ToolScriptEvents.clear(type);
    }

    /** The Arc tool a player holds: its id, chips, energy and capacity. Null when they hold none. */
    public Map<String, Object> heldTool(String player) {
        Reader r = reader;
        return r == null ? null : r.heldTool(player);
    }
}
