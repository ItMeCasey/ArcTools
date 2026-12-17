package com.itmecasey.arctools.client;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Vanilla's bobber, without the black string while its owner holds the Arc Fishing Rod: that line is drawn as plasma. */
public class ArcBobberRenderer extends FishingHookRenderer {
    private static final RenderType BOBBER = RenderType.entityCutout(new ResourceLocation("textures/entity/fishing_hook.png"));

    public ArcBobberRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FishingHook entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        Player owner = entity.getPlayerOwner();
        if (owner == null || Gear.kind(owner.getMainHandItem()) != Kind.ROD && Gear.kind(owner.getOffhandItem()) != Kind.ROD) {
            super.render(entity, yaw, partialTicks, pose, buffers, light);
            return;
        }
        // vanilla draws the bobber and the string in one method, so this is its bobber half
        pose.pushPose();
        pose.scale(0.5F, 0.5F, 0.5F);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        Matrix4f at = pose.last().pose();
        Matrix3f normal = pose.last().normal();
        VertexConsumer out = buffers.getBuffer(BOBBER);
        corner(out, at, normal, light, 0, 0, 0, 1);
        corner(out, at, normal, light, 1, 0, 1, 1);
        corner(out, at, normal, light, 1, 1, 1, 0);
        corner(out, at, normal, light, 0, 1, 0, 0);
        pose.popPose();
    }

    private static void corner(VertexConsumer out, Matrix4f at, Matrix3f normal, int light, int x, int y, int u, int v) {
        out.vertex(at, x - 0.5F, y - 0.5F, 0.0F).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(normal, 0.0F, 1.0F, 0.0F).endVertex();
    }
}
