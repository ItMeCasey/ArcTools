package com.itmecasey.arctools;

import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arcdriller.item.DrillMining;
import com.itmecasey.arctools.item.ArcHandheld;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** What a tool stack does: its chips, what the player turned down, and its energy. */
public final class Gear {
    public static final int DEFAULT_COLOR = 0x35D6FF;
    public static final int FILTER_SLOTS = 9;

    private Gear() {
    }

    public static Kind kind(ItemStack stack) {
        return stack.getItem() instanceof ArcHandheld tool ? tool.kind() : null;
    }

    public static Map<String, Integer> fitted(ItemStack stack) {
        return com.itmecasey.arcdriller.ModContent.AUGMENTS.getOrDefault(stack, Map.of());
    }

    public static int setting(ItemStack stack, String name, int otherwise) {
        return ModContent.SETTINGS.getOrDefault(stack, Map.<String, Integer>of()).getOrDefault(name, otherwise);
    }

    public static int color(ItemStack stack) {
        return setting(stack, "color", DEFAULT_COLOR);
    }

    public static float volume(ItemStack stack) {
        return setting(stack, "volume", 100) / 100.0F;
    }

    public static boolean safe(ItemStack stack) {
        return setting(stack, "safe", 1) != 0;
    }

    /** The drill's numbers for this stack's chips, with the cut turned down as far as the player chose. */
    public static Upgrades upgrades(ItemStack stack) {
        return new Upgrades(fitted(stack), setting(stack, "width", 8), setting(stack, "height", 8), setting(stack, "depth", 8));
    }

    public static int timber(ItemStack stack) {
        return Math.min(ToolRules.timber(fitted(stack)), setting(stack, "timber", Integer.MAX_VALUE));
    }

    public static int vein(ItemStack stack) {
        return Math.min(ToolRules.vein(fitted(stack)), setting(stack, "vein", Integer.MAX_VALUE));
    }

    public static int lightLevel(ItemStack stack) {
        return Math.min(15, Math.max(1, setting(stack, "light", 15)));
    }

    /** Whether a lantern has been switched on. */
    public static boolean lit(ItemStack stack) {
        return setting(stack, "on", 0) != 0;
    }

    public static boolean has(ItemStack stack, String chip) {
        return fitted(stack).getOrDefault(chip, 0) > 0;
    }

    public static int energy(ItemStack stack) {
        return ArcDrillItem.energy(stack);
    }

    public static int capacity(ItemStack stack) {
        return new Upgrades(fitted(stack)).capacity();
    }

    /** FE for one use of the tool: one block, one cast, or one second of light. */
    public static int cost(ItemStack stack) {
        Kind kind = kind(stack);
        if (kind == Kind.LANTERN) {
            return ToolRules.withEfficiency(ToolRules.LANTERN_FE, fitted(stack));
        }
        if (kind == Kind.GRAPPLE || kind == Kind.ROD) {
            return ToolRules.withEfficiency(ToolRules.CAST_FE, fitted(stack));
        }
        return new Upgrades(fitted(stack)).energyPerBlock();
    }

    /** True if the tool can pay for a use now, after drawing from the player's battery packs if it has to. */
    public static boolean ready(Player player, ItemStack stack) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        if (energy(stack) < cost(stack) && player instanceof ServerPlayer server) {
            DrillMining.refill(server, stack);
        }
        return energy(stack) >= cost(stack);
    }

    public static void spend(Player player, ItemStack stack) {
        if (!player.getAbilities().instabuild) {
            ArcDrillItem.setEnergy(stack, energy(stack) - cost(stack));
        }
    }

    public static List<String> filterItems(ItemStack stack) {
        List<String> out = new ArrayList<>(ModContent.FILTER.getOrDefault(stack, List.of()));
        while (out.size() < FILTER_SLOTS) {
            out.add("");
        }
        return out.subList(0, FILTER_SLOTS);
    }

    /** Whether a drop goes to the player: filter 0 is off, 1 throws the listed items away, 2 keeps only them. */
    public static boolean keeps(ItemStack tool, ItemStack drop) {
        int mode = setting(tool, "filter", 0);
        if (mode == 0) {
            return true;
        }
        boolean listed = filterItems(tool).contains(BuiltInRegistries.ITEM.getKey(drop.getItem()).toString());
        return mode == 1 ? !listed : listed;
    }

    public static void sound(ServerLevel level, Vec3 at, ItemStack stack, String name) {
        float volume = volume(stack);
        if (volume > 0) {
            level.playSound(null, at.x, at.y, at.z, ModContent.sound(name), SoundSource.PLAYERS, volume, 1.0F);
        }
    }
}
