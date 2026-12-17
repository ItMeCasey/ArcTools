package com.itmecasey.arctools.mixin;

import com.itmecasey.arctools.client.EmissiveQuad;
import com.itmecasey.arctools.client.ToolModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Dropped and framed tools are drawn from their flat icon, and the glowing faces of a tool at full brightness. */
// core-bypass: Fabric has no per-context or per-quad light hook for a baked item model, and Core has no counterpart
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true)
    private BakedModel arctools$flat(BakedModel model, ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay, BakedModel original) {
        return ToolModel.forContext(model, context);
    }

    @Redirect(method = "renderQuadList", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBulkData(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;FFFII)V"))
    private void arctools$glow(VertexConsumer out, PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue, int light, int overlay) {
        out.putBulkData(pose, quad, red, green, blue, quad instanceof EmissiveQuad ? LightTexture.FULL_BRIGHT : light, overlay);
    }
}
