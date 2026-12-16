package com.itmecasey.arctools;

import com.itmecasey.arceffects.api.Anchor;
import com.itmecasey.arceffects.api.ArcEffects;
import com.itmecasey.arctools.compat.KittedSlot;
import com.itmecasey.arctools.script.ToolScriptEvents;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Keeps a light block and a glow with every player whose lantern is lit. */
public final class Lanterns {
    private static final class Lit {
        ServerLevel level;
        BlockPos pos;
        UUID glow;
        ItemStack stack;
        int color;
        int radius;
        int ticks;
    }

    private static final Map<UUID, Lit> LIT = new HashMap<>();

    private Lanterns() {
    }

    static boolean claimed(ServerLevel level, BlockPos pos) {
        for (Lit lit : LIT.values()) {
            if (lit.level == level && pos.equals(lit.pos)) {
                return true;
            }
        }
        return false;
    }

    /** The lantern a player carries lit: main hand, off hand, then Kitted's lantern slot. Empty if none. */
    public static ItemStack carried(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (burning(held)) {
                return held;
            }
        }
        if (BarelyCoreMods.isLoaded("kitted")) {
            for (ItemStack worn : KittedSlot.worn(player)) {
                if (burning(worn)) {
                    return worn;
                }
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean burning(ItemStack stack) {
        return Gear.kind(stack) == Kind.LANTERN && Gear.setting(stack, "on", 1) != 0;
    }

    public static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            tick(player);
        }
        Iterator<Map.Entry<UUID, Lit>> all = LIT.entrySet().iterator();
        while (all.hasNext()) {
            Map.Entry<UUID, Lit> entry = all.next();
            if (server.getPlayerList().getPlayer(entry.getKey()) == null) {
                Lit gone = entry.getValue();
                all.remove();
                douse(gone);
            }
        }
    }

    /** One tick of one player's lantern. */
    public static void tick(ServerPlayer player) {
        ItemStack stack = player.isAlive() && !player.isSpectator() ? carried(player) : ItemStack.EMPTY;
        if (!stack.isEmpty() && !Gear.ready(player, stack)) {
            stack = ItemStack.EMPTY;
        }
        Lit lit = LIT.get(player.getUUID());
        if (stack.isEmpty()) {
            if (lit != null) {
                LIT.remove(player.getUUID());
                douse(lit);
                Gear.sound(player.level(), player.position(), lit.stack, "lantern_off");
            }
            return;
        }
        ServerLevel level = player.level();
        if (lit != null && lit.level != level) {
            LIT.remove(player.getUUID());
            douse(lit);
            lit = null;
        }
        int color = Gear.color(stack);
        int radius = ToolRules.glowRadius(Gear.fitted(stack));
        if (lit == null) {
            lit = new Lit();
            lit.level = level;
            LIT.put(player.getUUID(), lit);
            Gear.sound(level, player.position(), stack, "lantern_on");
            ToolScriptEvents.fire("lantern", player.getName().getString(), 1);
        }
        lit.stack = stack;
        if (lit.glow == null || lit.color != color || lit.radius != radius) {
            if (lit.glow != null) {
                ArcEffects.stop(level, player.position(), lit.glow);
            }
            lit.color = color;
            lit.radius = radius;
            boolean inWorld = level.getEntity(player.getId()) == player;
            Anchor at = inWorld ? Anchor.on(player, 0.5, 0.7, 0.5) : Anchor.at(player.position());
            lit.glow = ArcEffects.beam("straight", "motes").color(color).intensity(0.8F).width(0.01F).light(radius).silent()
                    .from(at).to(at).life(0).play(level);
        }
        place(lit, player, Gear.lightLevel(stack));
        if (++lit.ticks % 20 == 0) {
            Gear.spend(player, stack);
        }
    }

    private static void place(Lit lit, ServerPlayer player, int brightness) {
        ServerLevel level = lit.level;
        BlockPos eyes = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        BlockPos spot = null;
        for (BlockPos candidate : new BlockPos[] {eyes, eyes.above(), eyes.below()}) {
            BlockState there = level.getBlockState(candidate);
            if (there.isAir() || there.is(ModContent.LIGHT)) {
                spot = candidate;
                break;
            }
        }
        BlockPos old = lit.pos;
        lit.pos = spot;
        if (spot != null) {
            BlockState wanted = ModContent.LIGHT.defaultBlockState().setValue(LanternLightBlock.LEVEL, brightness);
            if (level.getBlockState(spot) != wanted) {
                level.setBlock(spot, wanted, Block.UPDATE_ALL);
            }
        }
        if (old != null && !old.equals(spot)) {
            clearBlock(level, old);
        }
    }

    private static void clearBlock(ServerLevel level, BlockPos pos) {
        if (!claimed(level, pos) && level.isLoaded(pos) && level.getBlockState(pos).is(ModContent.LIGHT)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static void douse(Lit lit) {
        BlockPos pos = lit.pos;
        lit.pos = null;
        if (pos != null) {
            clearBlock(lit.level, pos);
        }
        if (lit.glow != null) {
            ArcEffects.stop(lit.level, pos == null ? net.minecraft.world.phys.Vec3.ZERO : net.minecraft.world.phys.Vec3.atCenterOf(pos), lit.glow);
        }
    }

    public static void clear() {
        for (Lit lit : LIT.values().toArray(Lit[]::new)) {
            douse(lit);
        }
        LIT.clear();
    }
}
