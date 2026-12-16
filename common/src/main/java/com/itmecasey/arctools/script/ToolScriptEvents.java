package com.itmecasey.arctools.script;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Logger;

/** Listeners scripts put on what the tools do. Kept per script type, so a reload replaces its own and nothing else. */
public final class ToolScriptEvents {
    public static final List<String> NAMES = List.of("vein", "timber", "area", "harvest", "grapple", "lantern");

    private record Listener(String type, String name, Consumer<Map<String, Object>> fn) {
    }

    private static final List<Listener> LISTENERS = new ArrayList<>();
    private static final Logger LOG = Logger.getLogger("arctools");

    private ToolScriptEvents() {
    }

    static synchronized boolean on(String type, String name, Consumer<Map<String, Object>> fn) {
        if (!NAMES.contains(name)) {
            LOG.warning("Arc Tools: there is no event named " + name);
            return false;
        }
        return LISTENERS.add(new Listener(type, name, fn));
    }

    public static synchronized void clear(String type) {
        LISTENERS.removeIf(listener -> listener.type.equals(type));
    }

    public static void fire(String name, String player, int count) {
        List<Listener> now;
        synchronized (ToolScriptEvents.class) {
            now = List.copyOf(LISTENERS);
        }
        for (Listener listener : now) {
            if (listener.name.equals(name)) {
                try {
                    listener.fn.accept(Map.of("event", name, "player", player, "count", count));
                } catch (RuntimeException | LinkageError e) {
                    LOG.warning("Arc Tools: a script listener for " + name + " failed: " + e);
                }
            }
        }
    }
}
