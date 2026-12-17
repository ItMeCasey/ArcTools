package com.itmecasey.arctools.client;

/** The client half of {@link com.itmecasey.arctools.ArcTools}. Call it on the client only. */
public final class ArcToolsClient {
    private ArcToolsClient() {
    }

    public static void init() {
        com.itmecasey.barelycore.api.client.BarelyCoreClient.screen(com.itmecasey.arctools.Menus.SETTINGS, ToolSettingsScreen::new);
    }
}
