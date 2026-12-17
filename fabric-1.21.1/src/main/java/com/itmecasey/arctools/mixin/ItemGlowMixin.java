package com.itmecasey.arctools.mixin;

import com.itmecasey.arctools.client.GlowQuad;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.ItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Draws the glowing parts of the tools lit, as NeoForge and Forge do from the light baked into the quad. */
// core-bypass: Fabric's item renderer ignores a quad's baked light, and Core has no counterpart
@Mixin(ItemRenderer.class)
public abstract class ItemGlowMixin {
    @Redirect(method = "renderQuadList", at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/vertex/VertexConsumer;putBulkData(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;FFFFII)V"))
    private void arctools$glow(VertexConsumer buffer, PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue, float alpha,
            int light, int overlay) {
        buffer.putBulkData(pose, quad, red, green, blue, alpha, quad instanceof GlowQuad glow ? glow.lit(light) : light, overlay);
    }
}
