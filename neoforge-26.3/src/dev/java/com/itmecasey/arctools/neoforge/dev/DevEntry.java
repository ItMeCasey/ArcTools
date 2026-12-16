package com.itmecasey.arctools.neoforge.dev;

/** Starts the dev checks when the build has them (-PdevTools) and they were asked for. */
public final class DevEntry {
    private DevEntry() {
    }

    public static void install(boolean client) {
        if (System.getenv("MOD_SELFTEST") != null) {
            SelfTest.install();
        }
        if (client && (System.getenv("ARCTOOLS_SHOTS") != null || System.getenv("ARCTOOLS_PLAY") != null)) {
            ToolTour.install();
        }
    }
}
