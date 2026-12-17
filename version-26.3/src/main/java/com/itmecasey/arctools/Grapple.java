package com.itmecasey.arctools;

import com.itmecasey.arceffects.api.Anchor;
import com.itmecasey.arceffects.api.ArcEffects;
import com.itmecasey.arctools.script.ToolScriptEvents;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The grappling hooks that are out. A hook is a vanilla item display moved by the server, with an Arc Effects tether to its
 * owner's hand, so it needs no entity type or renderer of its own.
 */
public final class Grapple {
    /** Marks the display entities that are hooks, so one left behind by a crash can be told apart and removed. */
    public static final String TAG = "arctools_hook";
    private static final double CAST_SPEED = 2.4;
    private static final double GRAVITY = 0.03;
    private static final int MAX_REEL_TICKS = 160;

    private enum State {
        FLYING, STUCK, HOOKED, REELING
    }

    private static final class Hook {
        ServerLevel level;
        Display.ItemDisplay head;
        InteractionHand hand;
        ItemStack stack;
        UUID tether;
        State state = State.FLYING;
        Vec3 at;
        Vec3 velocity;
        Entity caught;
        int ticks;
    }

    private static final Map<UUID, Hook> HOOKS = new HashMap<>();

    private Grapple() {
    }

    /** Whether an entity coming off the disk is a hook head, saved by a server that stopped badly, and is not to be loaded. */
    public static boolean stale(Entity entity) {
        return entity.entityTags().contains(TAG);
    }

    public static boolean out(ServerPlayer player) {
        return HOOKS.containsKey(player.getUUID());
    }

    /** Where the player's hook is, or null. For the self test. */
    public static Vec3 position(ServerPlayer player) {
        Hook hook = HOOKS.get(player.getUUID());
        return hook == null ? null : hook.at;
    }

    public static void cast(ServerPlayer player, InteractionHand hand) {
        ServerLevel level = player.level();
        Hook hook = new Hook();
        hook.level = level;
        hook.hand = hand;
        hook.stack = player.getItemInHand(hand);
        hook.at = player.getEyePosition().add(player.getLookAngle().scale(0.6));
        hook.velocity = player.getLookAngle().scale(CAST_SPEED);
        hook.head = EntityTypes.ITEM_DISPLAY.create(level, EntitySpawnReason.TRIGGERED);
        if (hook.head == null) {
            return;
        }
        ItemStack look = new ItemStack(ModContent.item(Kind.GRAPPLE));
        look.set(DataComponents.ITEM_MODEL, ModContent.id("arc_grapple_head"));
        hook.head.getSlot(0).set(look);
        hook.head.addTag(TAG);
        hook.head.snapTo(hook.at.x, hook.at.y, hook.at.z, player.getYRot() + 180, -player.getXRot());
        level.addFreshEntity(hook.head);
        hook.tether = ArcEffects.beam("straight", "plasma").color(Gear.color(hook.stack)).width(0.35F).silent()
                .from(level.getEntity(player.getId()) == player ? Anchor.hand(player, hand, new Vec3(0.43, -0.20, 1.0), new Vec3(0.34, -0.30, 0.95)) : Anchor.at(player.getEyePosition())).to(Anchor.middle(hook.head)).life(0).play(level);
        HOOKS.put(player.getUUID(), hook);
        Gear.sound(level, player.position(), hook.stack, "cast");
    }

    public static void reel(ServerPlayer player) {
        Hook hook = HOOKS.get(player.getUUID());
        if (hook == null) {
            return;
        }
        Gear.sound(player.level(), player.position(), hook.stack, "reel");
        switch (hook.state) {
            case STUCK -> {
                hook.state = State.REELING;
                hook.ticks = 0;
                ToolScriptEvents.fire("grapple", player.getName().getString(), (int) player.position().distanceTo(hook.at));
            }
            case HOOKED -> {
                Entity caught = hook.caught;
                Vec3 pull = player.position().subtract(caught.position());
                double speed = ToolRules.grapplePull(Gear.fitted(hook.stack));
                if (caught instanceof ItemEntity) {
                    caught.setDeltaMovement(pull.scale(0.2).add(0, 0.25, 0));
                } else {
                    caught.setDeltaMovement(pull.scale(0.14 * speed).add(0, Math.sqrt(pull.length()) * 0.1, 0));
                }
                caught.syncVelocity = true;
                ToolScriptEvents.fire("grapple", player.getName().getString(), (int) pull.length());
                drop(player.getUUID(), hook);
            }
            default -> drop(player.getUUID(), hook);
        }
    }

    public static void tick(MinecraftServer server) {
        if (HOOKS.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Hook>> all = HOOKS.entrySet().iterator();
        while (all.hasNext()) {
            Map.Entry<UUID, Hook> entry = all.next();
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Hook hook = entry.getValue();
            if (player == null || !step(player, hook)) {
                remove(hook);
                all.remove();
            }
        }
    }

    /** One tick of one player's hook, if they have one out. For the self test, whose player is not in the player list. */
    public static void tick(ServerPlayer player) {
        Hook hook = HOOKS.get(player.getUUID());
        if (hook != null && !step(player, hook)) {
            drop(player.getUUID(), hook);
        }
    }

    /** One tick of one hook; false when it is finished. */
    private static boolean step(ServerPlayer player, Hook hook) {
        if (!player.isAlive() || player.level() != hook.level || hook.head.isRemoved()
                || Gear.kind(player.getItemInHand(hook.hand)) != Kind.GRAPPLE) {
            return false;
        }
        int range = ToolRules.grappleRange(Gear.fitted(hook.stack));
        switch (hook.state) {
            case FLYING -> {
                Vec3 next = hook.at.add(hook.velocity);
                BlockHitResult block = hook.level.clip(new ClipContext(hook.at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
                Vec3 end = block.getType() == HitResult.Type.MISS ? next : block.getLocation();
                EntityHitResult entity = ProjectileUtil.getEntityHitResult(hook.level, player, hook.at, end,
                        new AABB(hook.at, end).inflate(1.0), e -> e != player && !e.isSpectator() && (e instanceof LivingEntity || e instanceof ItemEntity), 0.3F);
                if (entity != null) {
                    hook.state = State.HOOKED;
                    hook.caught = entity.getEntity();
                    hook.at = hook.caught.getBoundingBox().getCenter();
                    Gear.sound(hook.level, hook.at, hook.stack, "hook");
                } else if (block.getType() != HitResult.Type.MISS) {
                    hook.state = State.STUCK;
                    hook.at = end;
                    Gear.sound(hook.level, hook.at, hook.stack, "hook");
                } else {
                    hook.at = next;
                    hook.velocity = hook.velocity.add(0, -GRAVITY, 0);
                }
            }
            case HOOKED -> {
                if (hook.caught.isRemoved() || hook.caught.level() != hook.level) {
                    return false;
                }
                hook.at = hook.caught.getBoundingBox().getCenter();
            }
            case STUCK -> {
            }
            case REELING -> {
                Vec3 to = hook.at.subtract(player.position().add(0, 0.9, 0));
                double left = to.length();
                if (left < 1.6 || ++hook.ticks > MAX_REEL_TICKS) {
                    // a last hop, enough to clear the lip of a ledge
                    player.setDeltaMovement(player.getDeltaMovement().scale(0.35).add(0, 0.42, 0));
                    player.syncVelocity = true;
                    player.resetFallDistance();
                    return false;
                }
                double speed = Math.min(ToolRules.grapplePull(Gear.fitted(hook.stack)), 0.35 + hook.ticks * 0.12);
                player.setDeltaMovement(to.normalize().scale(speed).add(0, 0.06, 0));
                player.syncVelocity = true;
                player.resetFallDistance();
            }
        }
        if (hook.state != State.REELING && player.position().distanceTo(hook.at) > range) {
            return false;
        }
        hook.head.setPos(hook.at.x, hook.at.y, hook.at.z);
        return true;
    }

    private static void drop(UUID owner, Hook hook) {
        remove(hook);
        HOOKS.remove(owner);
    }

    private static void remove(Hook hook) {
        ArcEffects.stop(hook.level, hook.at, hook.tether);
        hook.head.discard();
    }

    public static void clear() {
        HOOKS.values().forEach(Grapple::remove);
        HOOKS.clear();
    }
}
