package com.itmecasey.arctools;

import com.itmecasey.arctools.menu.ToolSettingsMenu;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;

/** The mod's menus, made by Barely Core when {@link ArcTools#init} runs. */
public final class Menus {
    public static BarelyCoreMenu<ToolSettingsMenu, Boolean> SETTINGS;

    private Menus() {
    }
}
