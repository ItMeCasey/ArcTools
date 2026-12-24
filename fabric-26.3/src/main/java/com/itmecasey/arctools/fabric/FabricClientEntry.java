package com.itmecasey.arctools.fabric;

import com.itmecasey.arctools.client.ArcBobberRenderer;
import com.itmecasey.arctools.client.ArcToolsClient;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.EntityTypes;

/** Fabric client entry. */
public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ArcToolsClient.init();
        // core-bypass: Core registers block entity renderers, not entity renderers
        EntityRenderers.register(EntityTypes.FISHING_BOBBER, ArcBobberRenderer::new);
    }
}
