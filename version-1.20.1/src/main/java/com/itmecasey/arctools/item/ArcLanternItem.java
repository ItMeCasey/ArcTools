package com.itmecasey.arctools.item;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.ModContent;
import java.util.HashMap;
import java.util.Map;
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResultHolder<ItemStack> settings = ArcHandheld.settings(level, player, hand);
        if (settings != null) {
            return settings;
        }
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            Map<String, Integer> next = new HashMap<>(ModContent.SETTINGS.getOrDefault(stack, Map.of()));
            next.put("on", Gear.lit(stack) ? 0 : 1);
            ModContent.SETTINGS.set(stack, Map.copyOf(next));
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
