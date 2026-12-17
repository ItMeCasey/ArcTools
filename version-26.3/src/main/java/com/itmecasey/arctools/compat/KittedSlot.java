package com.itmecasey.arctools.compat;

import com.itmecasey.arctools.ModContent;
import com.itmecasey.kitted.api.AccessoryHelper;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Reads Kitted's lantern slot. Only touched when Kitted is installed. */
public final class KittedSlot {
    private KittedSlot() {
    }

    public static List<ItemStack> worn(ServerPlayer player) {
        return AccessoryHelper.getEquipped(player, ModContent.id("lantern"));
    }
}
