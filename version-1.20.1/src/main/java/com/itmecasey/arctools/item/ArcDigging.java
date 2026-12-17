package com.itmecasey.arctools.item;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.Mining;
import com.itmecasey.arctools.ToolRules;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the pickaxe, axe, shovel and hoe do on top of the vanilla tool. In this version each is its own vanilla class, so the
 * four items call in here.
 */
final class ArcDigging {
    private ArcDigging() {
    }

    static float speed(ItemStack stack, float vanilla) {
        if (Gear.energy(stack) < Gear.cost(stack)) {
            return 0.0F;
        }
        return vanilla > 1.0F ? vanilla * ToolRules.digSpeed(Gear.fitted(stack)) : vanilla;
    }

    static boolean canBreak(BlockState state, Player player) {
        ItemStack stack = player.getMainHandItem();
        if (player.getAbilities().instabuild || Gear.kind(stack) == null) {
            return true;
        }
        if (Gear.safe(stack) && state.hasBlockEntity()) {
            return false;
        }
        return Gear.ready(player, stack);
    }

    static boolean mined(ItemStack stack, BlockState state, BlockPos pos, LivingEntity owner) {
        if (owner instanceof ServerPlayer player) {
            Gear.spend(player, stack);
            Mining.after(player, stack, state, pos);
        }
        return true;
    }

    /** A held tool that has run dry tops itself up from battery packs, so it can start digging again. */
    static void tick(ItemStack stack, Entity owner, boolean selected) {
        if (!selected || !(owner instanceof ServerPlayer player) || player.getMainHandItem() != stack) {
            return;
        }
        if (Gear.energy(stack) < Gear.cost(stack)) {
            Gear.ready(player, stack);
        }
        Mining.pull(player, stack);
    }

    static InteractionResult useOn(Kind kind, UseOnContext context, Function<UseOnContext, InteractionResult> vanilla) {
        Player player = context.getPlayer();
        if (player == null) {
            return vanilla.apply(context);
        }
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        ItemStack stack = context.getItemInHand();
        if (!Gear.ready(player, stack)) {
            return InteractionResult.FAIL;
        }
        if (kind == Kind.HOE && Gear.has(stack, "harvest")) {
            InteractionResult harvested = Mining.harvest(context);
            if (harvested != null) {
                return harvested;
            }
        }
        InteractionResult result = vanilla.apply(context);
        if (result.consumesAction() && player instanceof ServerPlayer server) {
            Gear.spend(server, stack);
            if (kind == Kind.HOE || kind == Kind.SHOVEL) {
                for (UseOnContext next : Mining.around(context)) {
                    if (!Gear.ready(server, stack)) {
                        break;
                    }
                    if (vanilla.apply(next).consumesAction()) {
                        Gear.spend(server, stack);
                    }
                }
            }
        }
        return result;
    }
}
