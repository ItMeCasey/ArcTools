package com.itmecasey.arctools.mixin;

import com.itmecasey.arctools.Grapple;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// core-bypass: Core has no event for entities loading from disk: a grappling hook head left by a crash is not loaded back
@Mixin(PersistentEntitySectionManager.class)
public abstract class EntityLoadMixin {
    @Inject(method = "addEntity(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z", at = @At("HEAD"), cancellable = true)
    private void arctools$skipHookHeads(EntityAccess entity, boolean loaded, CallbackInfoReturnable<Boolean> cir) {
        if (loaded && entity instanceof Entity actual && Grapple.stale(actual)) {
            cir.setReturnValue(false);
        }
    }
}
