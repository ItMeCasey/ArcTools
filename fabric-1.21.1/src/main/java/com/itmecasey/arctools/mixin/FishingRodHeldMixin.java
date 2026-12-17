package com.itmecasey.arctools.mixin;

import com.itmecasey.arctools.item.ArcRodItem;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// core-bypass: a bobber only stays out for minecraft:fishing_rod in vanilla; NeoForge and Forge ask the item, Fabric does not
@Mixin(FishingHook.class)
public abstract class FishingRodHeldMixin {
    @Redirect(method = "shouldStopFishing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean arctools$holding(ItemStack stack, Item rod) {
        return stack.is(rod) || stack.getItem() instanceof ArcRodItem;
    }
}
