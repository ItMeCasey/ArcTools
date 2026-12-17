package com.itmecasey.arctools.item;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.Mining;
import com.itmecasey.arctools.ToolRules;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The pickaxe, axe, shovel and hoe: vanilla tools that run on FE and do more with chips. */
public class ArcDiggerItem extends Item implements ArcHandheld {
    private final Kind kind;

    public ArcDiggerItem(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public Kind kind() {
        return kind;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        if (Gear.energy(stack) < Gear.cost(stack)) {
            return 0.0F;
        }
        float speed = super.getDestroySpeed(stack, state);
        return speed > 1.0F ? speed * ToolRules.digSpeed(Gear.fitted(stack)) : speed;
    }

    @Override
    public boolean canDestroyBlock(ItemStack stack, BlockState state, Level level, BlockPos pos, LivingEntity user) {
        if (user instanceof Player player && player.getAbilities().instabuild) {
            return super.canDestroyBlock(stack, state, level, pos, user);
        }
        if (Gear.safe(stack) && state.hasBlockEntity()) {
            return false;
        }
        boolean powered = user instanceof Player player ? Gear.ready(player, stack) : Gear.energy(stack) >= Gear.cost(stack);
        return powered && super.canDestroyBlock(stack, state, level, pos, user);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity owner) {
        if (owner instanceof ServerPlayer player) {
            Gear.spend(player, stack);
            Mining.after(player, stack, state, pos);
        }
        return true;
    }

    /** A held tool that has run dry tops itself up from battery packs, so it can start digging again. */
    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, EquipmentSlot slot) {
        if (slot != EquipmentSlot.MAINHAND || !(owner instanceof ServerPlayer player)) {
            return;
        }
        if (Gear.energy(stack) < Gear.cost(stack)) {
            Gear.ready(player, stack);
        }
        Mining.pull(player, stack);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) {
            return super.useOn(context);
        }
        if (player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        ItemStack stack = context.getItemInHand();
        if (!Gear.ready(player, stack)) {
            return InteractionResult.FAIL;
        }
        if (kind == Kind.HOE && Gear.has(stack, "harvest")) {
            InteractionResult harvested = Mining.harvest(context);
            if (harvested != null) {
                return harvested;
            }
        }
        InteractionResult result = work(context);
        if (result.consumesAction() && player instanceof ServerPlayer server) {
            Gear.spend(server, stack);
            if (kind == Kind.HOE || kind == Kind.SHOVEL) {
                for (UseOnContext next : Mining.around(context)) {
                    if (!Gear.ready(server, stack)) {
                        break;
                    }
                    if (work(next).consumesAction()) {
                        Gear.spend(server, stack);
                    }
                }
            }
        }
        return result;
    }

    /**
     * Stripping, pathing and tilling belong to the vanilla tool classes on this Minecraft version, and NeoForge and Forge ask the
     * held stack whether it may do them. So the vanilla tool does the work, with one of its own kind standing in as the held stack.
     */
    private InteractionResult work(UseOnContext context) {
        Item vanilla = switch (kind) {
            case AXE -> Items.NETHERITE_AXE;
            case SHOVEL -> Items.NETHERITE_SHOVEL;
            case HOE -> Items.NETHERITE_HOE;
            default -> null;
        };
        if (vanilla == null) {
            return super.useOn(context);
        }
        BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), context.isInside());
        return vanilla.useOn(new UseOnContext(context.getLevel(), context.getPlayer(), context.getHand(), new ItemStack(vanilla), hit) {
        });
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        InteractionResult settings = ArcHandheld.settings(level, player);
        return settings != null ? settings : super.use(level, player, hand);
    }

    // core-bypass: NeoForge's and Forge's item hook for the re-equip animation; Core has no counterpart. No @Override: Fabric has the one below.
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    // core-bypass: Fabric's item hook for the same thing; the other loaders never call it
    public boolean allowComponentsUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    // core-bypass: NeoForge's and Forge's item hook for resetting a dig when the held stack changes; Core has no counterpart
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return oldStack.getItem() != newStack.getItem();
    }

    // core-bypass: Fabric's item hook for the same thing; the other loaders never call it
    public boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) {
        return oldStack.getItem() == newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        ArcHandheld.tooltip(stack, tooltip);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return ArcHandheld.barWidth(stack);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return Gear.color(stack);
    }
}
