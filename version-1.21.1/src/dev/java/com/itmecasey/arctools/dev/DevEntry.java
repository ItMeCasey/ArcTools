package com.itmecasey.arctools.dev;

/** Starts the dev checks when the build has them (-PdevTools) and they were asked for. */
public final class DevEntry {
    private DevEntry() {
    }

    public static void install(boolean client) {
        if (System.getenv("MOD_SELFTEST") != null) {
            SelfTest.install();
        }
    }
}
