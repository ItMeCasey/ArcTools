package com.itmecasey.arctools.dev;

/** Starts the dev checks when the build has them (-PdevTools) and they were asked for. */
public final class DevEntry {
    private DevEntry() {
    }

    public static void install(boolean client) {
        if (System.getenv("MOD_SELFTEST") != null) {
            SelfTest.install();
        }
        if (client && (System.getenv("ARCTOOLS_SHOTS") != null || System.getenv("ARCTOOLS_PLAY") != null)) {
            // the screenshot tour drives NeoForge's render events, so only that build has it
            try {
                Class.forName("com.itmecasey.arctools.neoforge.dev.ToolTour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("This build has no client tour", e);
            }
        }
    }
}
