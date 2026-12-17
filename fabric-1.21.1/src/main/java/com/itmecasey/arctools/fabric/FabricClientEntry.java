package com.itmecasey.arctools.fabric;

import com.itmecasey.arctools.client.ArcBobberRenderer;
import com.itmecasey.arctools.client.ArcToolsClient;
import com.itmecasey.arctools.client.ToolModel;
import net.fabricmc.api.ClientModInitializer;
// core-bypass: per-stack baked item models; Core has no model loading hook
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.world.entity.EntityType;

/** Fabric client entry. */
public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ArcToolsClient.init();
        // core-bypass: per-stack baked item models; Core has no model loading hook
        ModelLoadingPlugin.register(plugin -> plugin.modifyModelAfterBake().register((model, context) -> {
            ModelResourceLocation top = context.topLevelId();
            return model != null && top != null && top.getVariant().equals("inventory") ? ToolModel.wrap(top.id(), model) : model;
        }));
        // core-bypass: Core registers block entity renderers, not entity renderers
        EntityRendererRegistry.register(EntityType.FISHING_BOBBER, ArcBobberRenderer::new);
    }
}
