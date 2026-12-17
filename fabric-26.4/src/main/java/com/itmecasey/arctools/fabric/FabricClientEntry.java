package com.itmecasey.arctools.fabric;

import com.itmecasey.arctools.client.ArcToolsClient;
import net.fabricmc.api.ClientModInitializer;

/** Fabric client entry. */
public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ArcToolsClient.init();
    }
}
