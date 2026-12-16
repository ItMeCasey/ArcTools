package com.itmecasey.arctools;

import java.util.Map;

/** The numbers of the chips this mod adds or reads its own way. Plain Java; index 0 is no chip. */
public final class ToolRules {
    private static final int[] TIMBER = {0, 16, 32, 64, 128, 256};
    private static final int[] VEIN = {0, 16, 32, 48, 64, 96};
    private static final int[] GRAPPLE_RANGE = {24, 32, 40, 48, 56, 72};
    private static final double[] GRAPPLE_PULL = {0.9, 1.05, 1.2, 1.4, 1.6, 1.9};
    private static final int[] LIGHT_REACH = {12, 15, 18, 21, 24, 28};
    // small on purpose: Arc Effects draws the glow on every block face in the radius, every frame
    private static final int[] GLOW_RADIUS = {4, 4, 5, 5, 5, 6};
    private static final double[] SPEED_TIME = {1.0, 0.8, 0.65, 0.5, 0.4, 0.3};

    /** FE for one cast of the grappling hook or the fishing rod, before Efficiency. */
    public static final int CAST_FE = 500;
    /** FE a second the lantern burns, before Efficiency. */
    public static final int LANTERN_FE = 40;

    private ToolRules() {
    }

    static int tier(Map<String, Integer> fitted, String chip) {
        return Math.clamp(fitted.getOrDefault(chip, 0), 0, 5);
    }

    /** The most logs Timber fells besides the one broken. */
    public static int timber(Map<String, Integer> fitted) {
        return TIMBER[tier(fitted, "timber")];
    }

    /** The most ore blocks Vein mines besides the one broken. */
    public static int vein(Map<String, Integer> fitted) {
        return VEIN[tier(fitted, "vein")];
    }

    public static int grappleRange(Map<String, Integer> fitted) {
        return GRAPPLE_RANGE[tier(fitted, "range")];
    }

    /** Blocks a tick the grappling hook pulls at. */
    public static double grapplePull(Map<String, Integer> fitted) {
        return GRAPPLE_PULL[tier(fitted, "speed")];
    }

    /** How far from the player the lantern puts full-strength lights. Their light carries on another 14 blocks or so. */
    public static int lightReach(Map<String, Integer> fitted) {
        return LIGHT_REACH[tier(fitted, "range")];
    }

    public static int glowRadius(Map<String, Integer> fitted) {
        return GLOW_RADIUS[tier(fitted, "range")];
    }

    /** FE for an action that costs {@code base} with no chips. */
    public static int withEfficiency(int base, Map<String, Integer> fitted) {
        return Math.max(1, (int) Math.round(base * (1.0 - 0.1 * tier(fitted, "efficiency"))));
    }

    /** How many times faster than bare the Speed chip digs. */
    public static float digSpeed(Map<String, Integer> fitted) {
        return (float) (1.0 / SPEED_TIME[tier(fitted, "speed")]);
    }
}
