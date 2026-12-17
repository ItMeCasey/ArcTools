package com.itmecasey.arctools.mixin;

import com.itmecasey.arctools.Drops;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// core-bypass: Core has no fishing catch event, and the NeoForge and Forge events cannot change the catch: auto-smelt on the rod
@Mixin(FishingHook.class)
public abstract class FishingCatchMixin {
    @Redirect(method = "retrieve", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> arctools$catch(LootTable table, LootParams params) {
        ObjectArrayList<ItemStack> items = table.getRandomItems(params);
        Drops.caught(((FishingHook) (Object) this).getPlayerOwner(), items);
        return items;
    }
}
