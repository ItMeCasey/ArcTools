package com.itmecasey.arctools;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What the tools do to items the game is about to drop. Each loader calls in here from its own event or mixin, so the rules
 * are the same on all of them.
 */
public final class Drops {
    private record Break(Entity breaker, ItemStack tool) {
    }

    /** The block breaks whose drops are being spawned right now, for loaders without a block drops event. */
    private static final ThreadLocal<Deque<Break>> BREAKS = ThreadLocal.withInitial(ArrayDeque::new);

    private Drops() {
    }

    /** Auto-smelt, the filter and the Magnet chip on one dropped item. False if it is not to be dropped at all. */
    public static boolean knockedLoose(ServerLevel level, Entity breaker, ItemStack tool, ItemEntity drop) {
        Kind kind = Gear.kind(tool);
        if (kind == null || !kind.digs() || !(breaker instanceof Player)) {
            return true;
        }
        ItemStack stack = Gear.has(tool, "auto_smelt") ? Mining.smelted(level, drop.getItem()) : drop.getItem();
        if (!Gear.keeps(tool, stack)) {
            return false;
        }
        drop.setItem(stack);
        if (Gear.has(tool, "magnet")) {
            // long enough to see it leave the block before it glides over
            drop.setPickUpDelay(4);
        }
        return true;
    }

    /** Auto-smelt on the rod cooks the catch, in place. */
    public static void caught(Player player, List<ItemStack> items) {
        ItemStack rod = player == null ? ItemStack.EMPTY
                : Gear.kind(player.getMainHandItem()) == Kind.ROD ? player.getMainHandItem() : player.getOffhandItem();
        if (Gear.kind(rod) == Kind.ROD && Gear.has(rod, "auto_smelt") && player.level() instanceof ServerLevel level) {
            items.replaceAll(drop -> Mining.smelted(level, drop));
        }
    }

    public static void begin(Entity breaker, ItemStack tool) {
        BREAKS.get().push(new Break(breaker, tool == null ? ItemStack.EMPTY : tool));
    }

    public static void end() {
        BREAKS.get().poll();
    }

    /** Stands in for adding a block's dropped item to the world. */
    public static boolean spawn(Level level, Entity drop) {
        Break now = BREAKS.get().peek();
        if (now != null && level instanceof ServerLevel server && drop instanceof ItemEntity item
                && !knockedLoose(server, now.breaker, now.tool, item)) {
            return false;
        }
        return level.addFreshEntity(drop);
    }
}
