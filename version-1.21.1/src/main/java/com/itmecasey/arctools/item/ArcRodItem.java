package com.itmecasey.arctools.item;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import java.util.List;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** A vanilla fishing rod that pays FE for each cast. */
public class ArcRodItem extends FishingRodItem implements ArcHandheld {
    public ArcRodItem(Properties properties) {
        super(properties);
    }

    @Override
    public Kind kind() {
        return Kind.ROD;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.fishing == null) {
            InteractionResultHolder<ItemStack> settings = ArcHandheld.settings(level, player, hand);
            if (settings != null) {
                return settings;
            }
            if (!Gear.ready(player, stack)) {
                return InteractionResultHolder.fail(stack);
            }
            if (level instanceof ServerLevel server) {
                Gear.spend(player, stack);
                Gear.sound(server, player.position(), stack, "cast");
            }
        } else if (level instanceof ServerLevel server) {
            Gear.sound(server, player.position(), stack, "reel");
        }
        return super.use(level, player, hand);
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
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        ArcHandheld.tooltip(stack, tooltip::add);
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
