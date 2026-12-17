package com.itmecasey.arctools.item;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Grapple;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import com.itmecasey.arctools.Kind;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean out = player instanceof ServerPlayer server && Grapple.out(server);
        if (!out) {
            InteractionResultHolder<ItemStack> settings = ArcHandheld.settings(level, player, hand);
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
                return InteractionResultHolder.fail(stack);
            }
        }
        return InteractionResultHolder.consume(stack);
    }

    // core-bypass: Forge's item hook for the re-equip animation; Core has no counterpart. No @Override: Fabric has the one below.
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    // core-bypass: Fabric's item hook for the same thing; Forge never calls it
    public boolean allowNbtUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ArcHandheld.tooltip(stack, tooltip::add);
    }

    /** The enchantments on it are the chips at work; a glint would hide the model. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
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
