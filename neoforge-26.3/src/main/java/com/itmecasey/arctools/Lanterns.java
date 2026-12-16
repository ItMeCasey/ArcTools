package com.itmecasey.arctools;

import com.itmecasey.arceffects.api.Anchor;
import com.itmecasey.arceffects.api.ArcEffects;
import com.itmecasey.arctools.compat.KittedSlot;
import com.itmecasey.arctools.script.ToolScriptEvents;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Keeps a light block and a glow with every player whose lantern is lit. */
public final class Lanterns {
    private static final class Lit {
        ServerLevel level;
        Set<BlockPos> lights = new HashSet<>();
        BlockPos placedFrom;
        int placedReach;
        int placedLevel;
        UUID glow;
        ItemStack stack;
        int color;
        int radius;
        int ticks;
    }

    private static final Map<UUID, Lit> LIT = new HashMap<>();
    /** Switched off by the dev benchmark to measure the lights and the glow apart. */
    public static volatile boolean benchLights = true;

    private Lanterns() {
    }

    static boolean claimed(ServerLevel level, BlockPos pos) {
        for (Lit lit : LIT.values()) {
            if (lit.level == level && lit.lights.contains(pos)) {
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
        return Gear.kind(stack) == Kind.LANTERN && Gear.lit(stack);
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
        // the glow is off unless chosen: while it is on screen Arc Effects costs most of the frame rate
        if (Gear.setting(stack, "glow", 0) == 0) {
            if (lit.glow != null) {
                ArcEffects.stop(level, player.position(), lit.glow);
                lit.glow = null;
            }
        } else if (lit.glow == null || lit.color != color || lit.radius != radius) {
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
        if (benchLights) place(lit, player, ToolRules.lightReach(Gear.fitted(stack)), Gear.lightLevel(stack));
        if (++lit.ticks % 20 == 0) {
            Gear.spend(player, stack);
        }
    }

    /** How far apart the lights stand. They sit on a grid fixed to the world, so walking only changes the ones at the edge. */
    private static final int SPACING = 6;

    /**
     * One light block cannot be brighter than 15 or reach much past a torch, so a lantern carries many: one at the player and
     * one at every grid point within its reach that the player can see.
     */
    private static void place(Lit lit, ServerPlayer player, int reach, int brightness) {
        ServerLevel level = lit.level;
        BlockPos eyes = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        boolean same = eyes.equals(lit.placedFrom) && reach == lit.placedReach && brightness == lit.placedLevel;
        if (same && lit.ticks % 20 != 0) {
            return;
        }
        lit.placedFrom = eyes;
        lit.placedReach = reach;
        lit.placedLevel = brightness;
        Set<BlockPos> wanted = new HashSet<>();
        for (BlockPos candidate : new BlockPos[] {eyes, eyes.above(), eyes.below()}) {
            if (free(level, candidate)) {
                wanted.add(candidate);
                break;
            }
        }
        Vec3 from = player.getEyePosition();
        int y = Math.floorDiv(eyes.getY(), 3) * 3;
        for (int x = Math.floorDiv(eyes.getX() - reach, SPACING) * SPACING; x <= eyes.getX() + reach; x += SPACING) {
            for (int z = Math.floorDiv(eyes.getZ() - reach, SPACING) * SPACING; z <= eyes.getZ() + reach; z += SPACING) {
                int dx = x - eyes.getX();
                int dz = z - eyes.getZ();
                if (dx * dx + dz * dz > reach * reach) {
                    continue;
                }
                // the first height at this spot that is open and in sight: level, then up a slope or down one
                for (int dy : new int[] {2, 5, -1, 8, -4}) {
                    BlockPos spot = new BlockPos(x, y + dy, z);
                    if (free(level, spot) && level.clip(new ClipContext(from, Vec3.atCenterOf(spot), ClipContext.Block.VISUAL,
                            ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS) {
                        wanted.add(spot);
                        break;
                    }
                }
            }
        }
        Set<BlockPos> old = lit.lights;
        lit.lights = wanted;
        BlockState state = ModContent.LIGHT.defaultBlockState().setValue(LanternLightBlock.LEVEL, brightness);
        for (BlockPos spot : wanted) {
            if (level.getBlockState(spot) != state) {
                level.setBlock(spot, state, Block.UPDATE_ALL);
            }
        }
        for (BlockPos spot : old) {
            if (!wanted.contains(spot)) {
                clearBlock(level, spot);
            }
        }
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        if (!level.isInWorldBounds(pos) || !level.isLoaded(pos)) {
            return false;
        }
        BlockState there = level.getBlockState(pos);
        return there.isAir() || there.is(ModContent.LIGHT);
    }

    private static void clearBlock(ServerLevel level, BlockPos pos) {
        if (!claimed(level, pos) && level.isLoaded(pos) && level.getBlockState(pos).is(ModContent.LIGHT)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    private static void douse(Lit lit) {
        Set<BlockPos> lights = lit.lights;
        lit.lights = new HashSet<>();
        lights.forEach(pos -> clearBlock(lit.level, pos));
        if (lit.glow != null) {
            ArcEffects.stop(lit.level, lit.placedFrom == null ? Vec3.ZERO : Vec3.atCenterOf(lit.placedFrom), lit.glow);
        }
    }

    public static void clear() {
        for (Lit lit : LIT.values().toArray(Lit[]::new)) {
            douse(lit);
        }
        LIT.clear();
    }
}
