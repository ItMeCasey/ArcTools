package com.itmecasey.arctools.fabric;

import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.ModContent;
import com.itmecasey.arctools.client.ArcBobberRenderer;
import com.itmecasey.arctools.client.ArcToolsClient;
import com.itmecasey.arctools.client.ToolModel;
import net.fabricmc.api.ClientModInitializer;
// core-bypass: per-stack baked item models; Core has no model loading hook
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.world.entity.EntityType;

/** Fabric client entry: the settings screen, the bobber's renderer and every tool's model wrapped to show its chips. */
public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ArcToolsClient.init();
        // core-bypass: Core registers block entity renderers, not entity renderers
        EntityRendererRegistry.register(EntityType.FISHING_BOBBER, ArcBobberRenderer::new);
        // core-bypass: per-stack baked item models; Core has no model loading hook
        ModelLoadingPlugin.register(plugin -> {
            plugin.addModels(ToolModel.pieces());
            plugin.modifyModelAfterBake().register((model, context) -> {
                if (context.id() instanceof ModelResourceLocation top && top.getNamespace().equals(ModContent.MODID)
                        && top.getVariant().equals("inventory")) {
                    Kind kind = ToolModel.byItem(top.getPath());
                    if (kind != null) {
                        return ToolModel.wrap(kind, model, id -> Minecraft.getInstance().getModelManager().getModel(id));
                    }
                }
                return model;
            });
        });
    }
}
