package com.itmecasey.arctools.client;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FishingHookRenderer;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;

/** Vanilla's bobber, without the black string while its owner holds the Arc Fishing Rod: that line is drawn as plasma. */
public class ArcBobberRenderer extends FishingHookRenderer {
    public ArcBobberRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void extractRenderState(FishingHook entity, FishingHookRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        Player owner = entity.getPlayerOwner();
        if (owner != null && (Gear.kind(owner.getMainHandItem()) == Kind.ROD || Gear.kind(owner.getOffhandItem()) == Kind.ROD)) {
            state.lineOriginOffset = new Vec3(0.0, 0.0001, 0.0);
        }
    }
}
