package com.itmecasey.arctools.item;

import com.itmecasey.arcdriller.Augments;
import com.itmecasey.arcdriller.item.ArcTool;
import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.Menus;
import com.itmecasey.arctools.menu.ToolSettingsMenu;
import com.itmecasey.barelycore.api.client.tooltip.TooltipLines;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/** What the seven tools share. Each is an Arc Driller tool: its chips and energy live in the drill's NBT. */
public interface ArcHandheld extends ArcTool {
    Kind kind();

    @Override
    default List<String> augmentSlots() {
        return kind().slots;
    }

    @Override
    default Map<String, Integer> fittedAugments(ItemStack stack) {
        return Gear.fitted(stack);
    }

    /** Stores the chips. Fortune, Silk Touch and the rod's Speed are the vanilla enchantments that do the same thing. */
    @Override
    default void applyAugments(ItemStack stack, Map<String, Integer> augments, HolderLookup.Provider registries) {
        if (augments.isEmpty()) {
            com.itmecasey.arcdriller.ModContent.AUGMENTS.remove(stack);
        } else {
            // the item's model reads them from here to show each chip
            com.itmecasey.arcdriller.ModContent.AUGMENTS.set(stack, Map.copyOf(augments));
        }
        Map<Enchantment, Integer> enchantments = new HashMap<>(EnchantmentHelper.getEnchantments(stack));
        if (kind().digs()) {
            boolean silk = augments.getOrDefault("silk_touch", 0) > 0;
            enchant(enchantments, Enchantments.BLOCK_FORTUNE, silk ? 0 : augments.getOrDefault("fortune", 0));
            enchant(enchantments, Enchantments.SILK_TOUCH, silk ? 1 : 0);
        } else if (kind() == Kind.ROD) {
            enchant(enchantments, Enchantments.FISHING_SPEED, Math.min(5, augments.getOrDefault("speed", 0)));
            enchant(enchantments, Enchantments.FISHING_LUCK, augments.getOrDefault("fortune", 0));
        }
        EnchantmentHelper.setEnchantments(enchantments, stack);
    }

    private static void enchant(Map<Enchantment, Integer> enchantments, Enchantment enchantment, int level) {
        if (level > 0) {
            enchantments.put(enchantment, level);
        } else {
            enchantments.remove(enchantment);
        }
    }

    @Override
    default int toolCapacity(ItemStack stack) {
        return Gear.capacity(stack);
    }

    @Override
    default boolean conflicts(String augment, String other) {
        return augment.equals("silk_touch") && other.equals("fortune") || augment.equals("fortune") && other.equals("silk_touch");
    }

    /** The tool as held, with every chip on it; the marker picks the large models. */
    @Override
    default ItemStack previewStack(ItemStack stack) {
        ItemStack preview = stack.copy();
        preview.getOrCreateTag().putInt("CustomModelData", 1);
        return preview;
    }

    @Override
    default float dockScale() {
        return kind() == Kind.LANTERN ? 0.6F : kind() == Kind.GRAPPLE ? 0.75F : 0.5F;
    }

    /** Opens the settings page if the player is sneaking; null if they are not, and the tool should do its own thing. */
    static InteractionResultHolder<ItemStack> settings(Level level, Player player, InteractionHand hand) {
        if (!player.isSecondaryUseActive()) {
            return null;
        }
        if (!level.isClientSide()) {
            Menus.SETTINGS.open((ServerPlayer) player, Component.translatable("gui.arctools.settings"), true,
                    (id, inventory, who) -> new ToolSettingsMenu(id, inventory));
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    static void tooltip(ItemStack stack, Consumer<Component> tooltip) {
        TooltipLines.build(lines -> lines.value(Component.translatable("tooltip.arctools.stored"),
                Component.translatable("tooltip.arctools.energy", Gear.energy(stack), Gear.capacity(stack)))).forEach(tooltip);
        Map<String, Integer> fitted = Gear.fitted(stack);
        for (String chip : Gear.kind(stack).slots) {
            int level = fitted.getOrDefault(chip, 0);
            if (level > 0) {
                var line = new ItemStack(Augments.chip(chip)).getHoverName().copy();
                tooltip.accept((level > 1 ? line.append(" " + level) : line).withStyle(ChatFormatting.AQUA));
            }
        }
    }

    static int barWidth(ItemStack stack) {
        return (int) Math.min(13, Math.round(13.0 * Gear.energy(stack) / Gear.capacity(stack)));
    }
}
