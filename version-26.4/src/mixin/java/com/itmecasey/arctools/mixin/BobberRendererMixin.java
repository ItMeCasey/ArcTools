package com.itmecasey.arctools.mixin;

import com.itmecasey.arctools.client.ArcBobberRenderer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// core-bypass: Core registers block entity renderers, not entity renderers. On 26.4 entity renderers are a client registry and no loader
// has a way left to replace vanilla's entry for the bobber.
@Mixin(EntityRenderers.class)
public abstract class BobberRendererMixin {
    @Inject(method = "createEntityRenderers", at = @At("RETURN"), cancellable = true)
    private static void arctools$bobber(EntityRendererProvider.Context context,
            CallbackInfoReturnable<Map<EntityType<?>, EntityRenderer<?, ?>>> cir) {
        Map<EntityType<?>, EntityRenderer<?, ?>> renderers = new HashMap<>(cir.getReturnValue());
        renderers.put(EntityTypes.FISHING_BOBBER, new ArcBobberRenderer(context));
        cir.setReturnValue(renderers);
    }
}
