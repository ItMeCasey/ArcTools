package com.itmecasey.arctools.item;

import com.itmecasey.arcdriller.Augments;
import com.itmecasey.arcdriller.item.ArcTool;
import net.minecraft.ChatFormatting;
import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.Menus;
import com.itmecasey.arctools.ModContent;
import com.itmecasey.arctools.menu.ToolSettingsMenu;
import com.itmecasey.barelycore.api.client.tooltip.TooltipLines;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;

/** What the seven tools share. Each is an Arc Driller tool: its chips and energy live in the drill's components. */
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
            stack.remove(com.itmecasey.arcdriller.ModContent.AUGMENTS);
            stack.remove(DataComponents.CUSTOM_MODEL_DATA);
        } else {
            stack.set(com.itmecasey.arcdriller.ModContent.AUGMENTS, Map.copyOf(augments));
            // the numbers the item model reads to show each chip: its level, in this tool's chip slot order
            stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(
                    kind().slots.stream().map(name -> (float) augments.getOrDefault(name, 0)).toList(), List.of(), List.of(), List.of()));
        }
        // the enchantments below are the chips at work; a glint would hide the model
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        if (kind().digs()) {
            boolean silk = augments.getOrDefault("silk_touch", 0) > 0;
            enchant(stack, registries, Enchantments.FORTUNE, silk ? 0 : augments.getOrDefault("fortune", 0));
            enchant(stack, registries, Enchantments.SILK_TOUCH, silk ? 1 : 0);
        } else if (kind() == Kind.ROD) {
            enchant(stack, registries, Enchantments.LURE, Math.min(5, augments.getOrDefault("speed", 0)));
            enchant(stack, registries, Enchantments.LUCK_OF_THE_SEA, augments.getOrDefault("fortune", 0));
        }
    }

    private static void enchant(ItemStack stack, HolderLookup.Provider registries, ResourceKey<Enchantment> key, int level) {
        var holder = registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
        EnchantmentHelper.updateEnchantments(stack, enchantments -> enchantments.set(holder, level));
    }

    @Override
    default int toolCapacity(ItemStack stack) {
        return Gear.capacity(stack);
    }

    @Override
    default boolean conflicts(String augment, String other) {
        return augment.equals("silk_touch") && other.equals("fortune") || augment.equals("fortune") && other.equals("silk_touch");
    }

    @Override
    default Identifier previewModel() {
        return ModContent.id(kind().item + "_preview");
    }

    @Override
    default float dockScale() {
        return kind() == Kind.LANTERN ? 0.6F : kind() == Kind.GRAPPLE ? 0.75F : 0.5F;
    }

    /** Opens the settings page if the player is sneaking; null if they are not, and the tool should do its own thing. */
    static InteractionResult settings(Level level, Player player) {
        if (!player.isSecondaryUseActive()) {
            return null;
        }
        if (!level.isClientSide()) {
            Menus.SETTINGS.open((ServerPlayer) player, Component.translatable("gui.arctools.settings"), true,
                    (id, inventory, who) -> new ToolSettingsMenu(id, inventory));
        }
        return InteractionResult.CONSUME;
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
