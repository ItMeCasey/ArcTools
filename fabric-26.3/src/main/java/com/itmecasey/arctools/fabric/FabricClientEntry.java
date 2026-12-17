package com.itmecasey.arctools.fabric;

import com.itmecasey.arctools.client.ArcBobberRenderer;
import com.itmecasey.arctools.client.ArcToolsClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.world.entity.EntityTypes;

/** Fabric client entry. */
public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ArcToolsClient.init();
        // core-bypass: Core registers block entity renderers, not entity renderers
        EntityRendererRegistry.register(EntityTypes.FISHING_BOBBER, ArcBobberRenderer::new);
    }
}
