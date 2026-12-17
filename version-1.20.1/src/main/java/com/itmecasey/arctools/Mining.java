package com.itmecasey.arctools;

import com.itmecasey.arcdriller.Upgrades;
import com.itmecasey.arcdriller.item.DrillMining;
import com.itmecasey.arctools.script.ToolScriptEvents;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/** What happens around the block a tool works on: the cut, veins, trees, harvesting and what becomes of the drops. */
public final class Mining {
    /** Fabric's ore tag and Forge's: this version has no tag the two share. */
    private static final TagKey<Block> ORES = TagKey.create(Registries.BLOCK, new ResourceLocation("c", "ores"));
    private static final TagKey<Block> FORGE_ORES = TagKey.create(Registries.BLOCK, new ResourceLocation("forge", "ores"));
    /** True while the blocks after the first are being broken, so they do not start cuts of their own. */
    private static boolean running;

    private Mining() {
    }

    /** Called after the player broke {@code state} at {@code pos} with an Arc tool. */
    public static void after(ServerPlayer player, ItemStack stack, BlockState state, BlockPos pos) {
        if (running || player.isSecondaryUseActive()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Kind kind = Gear.kind(stack);
        List<BlockPos> more;
        String event;
        if (kind == Kind.PICKAXE && Gear.vein(stack) > 0 && (state.is(ORES) || state.is(FORGE_ORES))) {
            more = connected(level, pos, other -> other.is(state.getBlock()), Gear.vein(stack));
            event = "vein";
        } else if (kind == Kind.AXE && Gear.timber(stack) > 0 && state.is(BlockTags.LOGS)) {
            more = connected(level, pos, other -> other.is(BlockTags.LOGS), Gear.timber(stack));
            event = "timber";
        } else if ((kind == Kind.PICKAXE || kind == Kind.SHOVEL) && stack.isCorrectToolForDrops(state)) {
            more = cut(player, stack, pos);
            event = "area";
        } else {
            return;
        }
        int broken = 0;
        running = true;
        try {
            for (BlockPos at : more) {
                BlockState there = level.getBlockState(at);
                if (there.isAir() || there.getDestroySpeed(level, at) < 0 || Gear.safe(stack) && there.hasBlockEntity()) {
                    continue;
                }
                if (event.equals("area") && !stack.isCorrectToolForDrops(there)) {
                    continue;
                }
                if (!Gear.ready(player, stack) || player.getMainHandItem() != stack) {
                    break;
                }
                if (player.gameMode.destroyBlock(at)) {
                    broken++;
                }
            }
        } finally {
            running = false;
        }
        if (broken > 0) {
            if (!event.equals("area")) {
                Gear.sound(level, Vec3.atCenterOf(pos), stack, event.equals("vein") ? "vein" : "fell");
            }
            ToolScriptEvents.fire(event, player.getName().getString(), broken);
        }
    }

    private static List<BlockPos> cut(ServerPlayer player, ItemStack stack, BlockPos pos) {
        Upgrades upgrades = Gear.upgrades(stack);
        if (upgrades.width() * upgrades.height() * upgrades.depth() <= 1) {
            return List.of();
        }
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = Shapes.block().clip(eye, eye.add(player.getLookAngle().scale(12)), pos);
        Direction face = hit != null ? hit.getDirection() : player.getDirection().getOpposite();
        List<BlockPos> out = new ArrayList<>();
        for (Upgrades.Offset offset : upgrades.cut()) {
            BlockPos at = DrillMining.place(pos, face, player.getDirection(), offset);
            if (!at.equals(pos)) {
                out.add(at.immutable());
            }
        }
        return out;
    }

    /** Matching blocks joined to {@code start} by a face, edge or corner, nearest first, without {@code start}. */
    private static List<BlockPos> connected(ServerLevel level, BlockPos start, Predicate<BlockState> matches, int most) {
        List<BlockPos> found = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> open = new ArrayDeque<>();
        open.add(start);
        seen.add(start);
        while (!open.isEmpty() && found.size() < most) {
            BlockPos here = open.poll();
            for (int x = -1; x <= 1; x++) {
                for (int y = -1; y <= 1; y++) {
                    for (int z = -1; z <= 1; z++) {
                        BlockPos next = here.offset(x, y, z);
                        if (found.size() < most && seen.add(next) && level.isLoaded(next) && matches.test(level.getBlockState(next))) {
                            found.add(next);
                            open.add(next);
                        }
                    }
                }
            }
        }
        return found;
    }

    /** The other places a hoe or shovel works when used on a block: its Width and Height, flat on the ground. */
    public static List<UseOnContext> around(UseOnContext context) {
        List<UseOnContext> out = new ArrayList<>();
        Upgrades upgrades = Gear.upgrades(context.getItemInHand());
        for (BlockPos at : square(context.getClickedPos(), context.getHorizontalDirection(), upgrades)) {
            if (!at.equals(context.getClickedPos())) {
                out.add(new UseOnContext(context.getPlayer(), context.getHand(),
                        new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.5, 0), context.getClickedFace(), at, false)));
            }
        }
        return out;
    }

    private static List<BlockPos> square(BlockPos center, Direction looking, Upgrades upgrades) {
        List<BlockPos> out = new ArrayList<>();
        int width = upgrades.width();
        int length = upgrades.height();
        for (int ahead = -(length - 1) / 2; ahead <= length / 2; ahead++) {
            for (int right = -(width - 1) / 2; right <= width / 2; right++) {
                out.add(center.relative(looking, ahead).relative(looking.getClockWise(), right));
            }
        }
        return out;
    }

    /** Harvests the grown crops of the area and replants them. Null if the clicked block is not a grown crop. */
    public static InteractionResult harvest(UseOnContext context) {
        BlockState clicked = context.getLevel().getBlockState(context.getClickedPos());
        if (!(clicked.getBlock() instanceof CropBlock first) || !first.isMaxAge(clicked)) {
            return null;
        }
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = context.getItemInHand();
        int harvested = 0;
        for (BlockPos at : square(context.getClickedPos(), context.getHorizontalDirection(), Gear.upgrades(stack))) {
            BlockState state = level.getBlockState(at);
            if (!(state.getBlock() instanceof CropBlock crop) || !crop.isMaxAge(state) || !level.mayInteract(player, at)) {
                continue;
            }
            if (!Gear.ready(player, stack)) {
                break;
            }
            List<ItemStack> drops = new ArrayList<>(Block.getDrops(state, level, at, null, player, stack));
            BlockState planted = crop.getStateForAge(0);
            ItemStack seed = crop.getCloneItemStack(level, at, planted);
            for (ItemStack drop : drops) {
                if (!seed.isEmpty() && drop.is(seed.getItem())) {
                    drop.shrink(1);
                    break;
                }
            }
            level.setBlock(at, planted, Block.UPDATE_ALL);
            for (ItemStack drop : drops) {
                ItemStack kept = drop.isEmpty() || !Gear.keeps(stack, drop) ? ItemStack.EMPTY : drop;
                if (!kept.isEmpty()) {
                    Block.popResource(level, at, kept);
                }
            }
            Gear.spend(player, stack);
            harvested++;
        }
        if (harvested > 0) {
            Gear.sound(level, Vec3.atCenterOf(context.getClickedPos()), stack, "harvest");
            ToolScriptEvents.fire("harvest", player.getName().getString(), harvested);
        }
        return InteractionResult.SUCCESS;
    }

    /** How far the Magnet chip reaches. */
    private static final double MAGNET_REACH = 8;

    /**
     * One tick of the Magnet chip on a held tool: nearby items and experience glide to the player, who picks them up as usual.
     */
    public static void pull(ServerPlayer player, ItemStack stack) {
        if (player.isSpectator() || !player.isAlive() || !Gear.has(stack, "magnet") || Gear.energy(stack) < Gear.cost(stack)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        AABB reach = player.getBoundingBox().inflate(MAGNET_REACH);
        for (ItemEntity drop : level.getEntitiesOfClass(ItemEntity.class, reach)) {
            ItemStack item = drop.getItem();
            if (!drop.isAlive() || drop.hasPickUpDelay() || player.getUUID().equals(((com.itmecasey.arctools.mixin.ItemEntityThrowerAccessor) drop).arctools$thrower()) || !Gear.keeps(stack, item)) {
                continue;
            }
            if (player.getInventory().getFreeSlot() < 0 && player.getInventory().getSlotWithRemainingSpace(item) < 0) {
                continue;
            }
            glide(drop, player);
        }
        for (ExperienceOrb orb : level.getEntitiesOfClass(ExperienceOrb.class, reach)) {
            glide(orb, player);
        }
    }

    private static void glide(Entity entity, ServerPlayer player) {
        Vec3 way = player.position().add(0, 0.6, 0).subtract(entity.position());
        double distance = way.length();
        if (distance < 0.3) {
            return;
        }
        Vec3 step = way.scale(Math.min(distance, 0.25 + 0.04 * (MAGNET_REACH - Math.min(distance, MAGNET_REACH))) / distance);
        // lift over a lip in the ground instead of pressing against it
        entity.setDeltaMovement(entity.horizontalCollision ? new Vec3(step.x, 0.3, step.z) : step.add(0, 0.04, 0));
        entity.hurtMarked = true;
    }

    public static ItemStack smelted(ServerLevel level, ItemStack drop) {
        SimpleContainer input = new SimpleContainer(drop);
        return level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level)
                .map(recipe -> recipe.assemble(input, level.registryAccess()))
                .filter(result -> !result.isEmpty())
                .map(result -> result.copyWithCount(result.getCount() * drop.getCount()))
                .orElse(drop);
    }
}
