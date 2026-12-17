package com.itmecasey.arctools.mixin;

import com.itmecasey.arctools.Drops;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// core-bypass: neither Core nor Forge has a block drops event: auto-smelt, the filter and the Magnet chip. Forge's drops go
// through an overload with one more argument than vanilla's, so this is not the Fabric mixin.
@Mixin(Block.class)
public abstract class ForgeBlockDropsMixin {
    private static final String DROP = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;"
            + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/world/item/ItemStack;Z)V";

    @Inject(method = DROP, at = @At("HEAD"), remap = false)
    private static void arctools$begin(BlockState state, Level level, BlockPos pos, BlockEntity blockEntity, Entity breaker, ItemStack tool,
            boolean dropXp, CallbackInfo ci) {
        Drops.begin(breaker, tool);
    }

    @Inject(method = DROP, at = @At("RETURN"), remap = false)
    private static void arctools$end(BlockState state, Level level, BlockPos pos, BlockEntity blockEntity, Entity breaker, ItemStack tool,
            boolean dropXp, CallbackInfo ci) {
        Drops.end();
    }

    @Redirect(method = "popResource(Lnet/minecraft/world/level/Level;Ljava/util/function/Supplier;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean arctools$spawn(Level level, Entity drop) {
        return Drops.spawn(level, drop);
    }
}
