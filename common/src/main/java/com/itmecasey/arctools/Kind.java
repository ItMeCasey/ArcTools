package com.itmecasey.arctools;

import java.util.List;

/** The seven tools, each with the chips it takes in slot order. */
public enum Kind {
    PICKAXE("arc_pickaxe", List.of("speed", "capacity", "efficiency", "fortune", "width", "height", "depth", "silk_touch", "auto_smelt", "vein", "magnet")),
    AXE("arc_axe", List.of("speed", "capacity", "efficiency", "fortune", "silk_touch", "timber", "magnet")),
    SHOVEL("arc_shovel", List.of("speed", "capacity", "efficiency", "fortune", "width", "height", "depth", "silk_touch", "magnet")),
    HOE("arc_hoe", List.of("speed", "capacity", "efficiency", "fortune", "width", "height", "silk_touch", "harvest", "magnet")),
    GRAPPLE("arc_grappling_hook", List.of("speed", "range", "capacity", "efficiency")),
    ROD("arc_fishing_rod", List.of("speed", "fortune", "capacity", "efficiency", "auto_smelt")),
    LANTERN("arc_lantern", List.of("range", "capacity", "efficiency"));

    public final String item;
    public final List<String> slots;

    Kind(String item, List<String> slots) {
        this.item = item;
        this.slots = slots;
    }

    public boolean digs() {
        return ordinal() <= HOE.ordinal();
    }
}
