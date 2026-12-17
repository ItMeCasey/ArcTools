package com.itmecasey.arctools;

/** Starts the dev checks. They only exist in builds made with -PdevTools. */
public final class DevHook {
    private DevHook() {
    }

    public static void install(boolean client) {
        try {
            Class.forName("com.itmecasey.arctools.dev.DevEntry").getMethod("install", boolean.class).invoke(null, client);
        } catch (ClassNotFoundException e) {
            if (System.getenv("MOD_SELFTEST") != null) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
