package com.itmecasey.arctools.menu;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Menus;
import com.itmecasey.arctools.ModContent;
import com.itmecasey.arctools.item.ArcHandheld;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The settings of the tool in the player's hand. Every change arrives as a button number. */
public class ToolSettingsMenu extends AbstractContainerMenu {
    public static final int INVENTORY_X = 51;
    public static final int INVENTORY_Y = 184;
    /**
     * The settings, in button order. "safe" and "on" flip, "filter" cycles, the {@code item} entries set a place of the
     * filter list (0 for the carried item, or an item's number plus one), and the rest are set to the value sent.
     */
    public static final List<String> SETTINGS = List.of("safe", "on", "glow", "filter", "volume", "color", "width", "height", "depth",
            "vein", "timber", "light", "item0", "item1", "item2", "item3", "item4", "item5", "item6", "item7", "item8");
    /** The color value that goes back to the tool's own color. */
    public static final int OWN_COLOR = 1 << 24;
    private static final int SHIFT = 25;

    private final InteractionHand hand;

    public ToolSettingsMenu(int id, Inventory inventory) {
        super(Menus.SETTINGS.type(), id);
        this.hand = inventory.player.getMainHandItem().getItem() instanceof ArcHandheld ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack held = inventory.player.getItemInHand(hand);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, INVENTORY_Y + 58));
        }
        // the tool being set up stays where it is
        for (int i = 0; i < slots.size(); i++) {
            Slot slot = slots.get(i);
            if (slot.getItem() == held) {
                Slot locked = new Slot(slot.container, slot.getContainerSlot(), slot.x, slot.y) {
                    @Override
                    public boolean mayPickup(Player player) {
                        return false;
                    }
                };
                locked.index = slot.index;
                slots.set(i, locked);
            }
        }
    }

    public static int button(String setting, int value) {
        return SETTINGS.indexOf(setting) << SHIFT | value;
    }

    public ItemStack tool(Player player) {
        ItemStack held = player.getItemInHand(hand);
        return held.getItem() instanceof ArcHandheld ? held : ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        ItemStack held = tool(player);
        int what = id >>> SHIFT;
        int value = id & (1 << SHIFT) - 1;
        if (held.isEmpty() || what < 0 || what >= SETTINGS.size()) {
            return false;
        }
        String setting = SETTINGS.get(what);
        if (setting.startsWith("item")) {
            List<String> items = Gear.filterItems(held);
            ItemStack chosen = value == 0 ? getCarried() : new ItemStack(BuiltInRegistries.ITEM.byId(value - 1));
            items.set(setting.charAt(4) - '0', chosen.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(chosen.getItem()).toString());
            ModContent.FILTER.set(held, List.copyOf(items));
            return true;
        }
        Map<String, Integer> next = new HashMap<>(ModContent.SETTINGS.getOrDefault(held, Map.of()));
        switch (setting) {
            case "safe" -> next.put(setting, Gear.safe(held) ? 0 : 1);
            case "on" -> next.put(setting, Gear.lit(held) ? 0 : 1);
            case "glow" -> next.put(setting, 1 - Gear.setting(held, setting, 1));
            case "filter" -> next.put(setting, (Gear.setting(held, setting, 0) + 1) % 3);
            case "color" -> {
                if (value >= OWN_COLOR) {
                    next.remove(setting);
                } else {
                    next.put(setting, value);
                }
            }
            default -> next.put(setting, value);
        }
        ModContent.SETTINGS.set(held, Map.copyOf(next));
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return !tool(player).isEmpty();
    }
}
