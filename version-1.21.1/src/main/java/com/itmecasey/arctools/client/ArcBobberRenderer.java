package com.itmecasey.arctools.client;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;

/** Vanilla's bobber, without the black string while its owner holds the Arc Fishing Rod: that line is drawn as plasma. */
public class ArcBobberRenderer extends FishingHookRenderer {
    public ArcBobberRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(FishingHook entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        Player owner = entity.getPlayerOwner();
        MultiBufferSource target = buffers;
        if (owner != null && (Gear.kind(owner.getMainHandItem()) == Kind.ROD || Gear.kind(owner.getOffhandItem()) == Kind.ROD)) {
            // this version draws the bobber and its string in one call; the string is all that uses line strips
            target = type -> type == RenderType.lineStrip() ? Nowhere.INSTANCE : buffers.getBuffer(type);
        }
        super.render(entity, yaw, partialTicks, pose, target, light);
    }

    /** Takes vertices and draws nothing. */
    private enum Nowhere implements VertexConsumer {
        INSTANCE;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            return this;
        }
    }
}
