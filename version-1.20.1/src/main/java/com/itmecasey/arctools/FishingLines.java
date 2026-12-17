package com.itmecasey.arctools;

import com.itmecasey.arceffects.api.Anchor;
import com.itmecasey.arceffects.api.ArcEffects;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.phys.Vec3;

/** The plasma line from an Arc Fishing Rod to its bobber. */
public final class FishingLines {
    private record Line(ServerLevel level, FishingHook bobber, UUID effect) {
    }

    private static final Map<UUID, Line> LINES = new HashMap<>();

    private FishingLines() {
    }

    public static void tick(MinecraftServer server) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            FishingHook bobber = player.fishing;
            if (bobber == null || LINES.containsKey(player.getUUID()) || bobber.isRemoved() || bobber.tickCount < 2) {
                continue;
            }
            InteractionHand hand = Gear.kind(player.getMainHandItem()) == Kind.ROD ? InteractionHand.MAIN_HAND
                    : Gear.kind(player.getOffhandItem()) == Kind.ROD ? InteractionHand.OFF_HAND : null;
            if (hand == null) {
                continue;
            }
            UUID effect = ArcEffects.beam("sag", "plasma").color(Gear.color(player.getItemInHand(hand))).width(0.3F).silent()
                    .from(Anchor.hand(player, hand, new Vec3(0.55, 0.21, 1.0), new Vec3(0.34, 0.55, 1.35))).to(Anchor.middle(bobber)).life(0).play(player.serverLevel());
            LINES.put(player.getUUID(), new Line(player.serverLevel(), bobber, effect));
        }
        Iterator<Map.Entry<UUID, Line>> all = LINES.entrySet().iterator();
        while (all.hasNext()) {
            Map.Entry<UUID, Line> entry = all.next();
            Line line = entry.getValue();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null || player.fishing != line.bobber || line.bobber.isRemoved()) {
                ArcEffects.stop(line.level, player == null ? Vec3.ZERO : player.position(), line.effect);
                all.remove();
            }
        }
    }

    public static void clear() {
        LINES.clear();
    }
}
