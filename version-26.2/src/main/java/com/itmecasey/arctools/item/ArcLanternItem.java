package com.itmecasey.arctools.item;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.ModContent;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Lights the way from a hand or from Kitted's lantern slot. The light itself is {@link com.itmecasey.arctools.Lanterns}. */
public class ArcLanternItem extends Item implements ArcHandheld {
    public ArcLanternItem(Properties properties) {
        super(properties);
    }

    @Override
    public Kind kind() {
        return Kind.LANTERN;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        InteractionResult settings = ArcHandheld.settings(level, player);
        if (settings != null) {
            return settings;
        }
        if (!level.isClientSide()) {
            ItemStack stack = player.getItemInHand(hand);
            Map<String, Integer> next = new HashMap<>(stack.getOrDefault(ModContent.SETTINGS, Map.of()));
            next.put("on", Gear.lit(stack) ? 0 : 1);
            stack.set(ModContent.SETTINGS, Map.copyOf(next));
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
