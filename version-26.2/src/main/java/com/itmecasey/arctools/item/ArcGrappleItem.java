package com.itmecasey.arctools.item;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Grapple;
import com.itmecasey.arctools.Kind;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Casts and reels like a fishing rod. Hooked in a block it pulls the player; hooked on something else it pulls that. */
public class ArcGrappleItem extends Item implements ArcHandheld {
    public ArcGrappleItem(Properties properties) {
        super(properties);
    }

    @Override
    public Kind kind() {
        return Kind.GRAPPLE;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean out = player instanceof ServerPlayer server && Grapple.out(server);
        if (!out) {
            InteractionResult settings = ArcHandheld.settings(level, player);
            if (settings != null) {
                return settings;
            }
        }
        if (player instanceof ServerPlayer server) {
            if (out) {
                Grapple.reel(server);
            } else if (Gear.ready(player, stack)) {
                Gear.spend(player, stack);
                Grapple.cast(server, hand);
            } else {
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.CONSUME;
    }

    // core-bypass: NeoForge's and Forge's item hook for the re-equip animation; Core has no counterpart. No @Override: Fabric has the one below.
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    // core-bypass: Fabric's item hook for the same thing; the other loaders never call it
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        ArcHandheld.tooltip(stack, tooltip);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return ArcHandheld.barWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Gear.color(stack);
    }
}
