package com.itmecasey.arctools.item;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The vanilla tool, running on FE. What the four digging tools share is in {@link ArcDigging}. */
public class ArcPickaxeItem extends PickaxeItem implements ArcHandheld {
    public ArcPickaxeItem(Properties properties) {
        super(ArcTier.INSTANCE, 1, -2.8F, properties);
    }

    @Override
    public Kind kind() {
        return Kind.PICKAXE;
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        return ArcDigging.speed(stack, super.getDestroySpeed(stack, state));
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return ArcDigging.canBreak(state, player) && super.canAttackBlock(state, level, pos, player);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity owner) {
        return ArcDigging.mined(stack, state, pos, owner);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        ArcDigging.tick(stack, owner, selected);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        return ArcDigging.useOn(Kind.PICKAXE, context, super::useOn);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        InteractionResultHolder<ItemStack> settings = ArcHandheld.settings(level, player, hand);
        return settings != null ? settings : super.use(level, player, hand);
    }

    // core-bypass: Forge's item hook for the re-equip animation; Core has no counterpart. No @Override: Fabric has the one below.
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || oldStack.getItem() != newStack.getItem();
    }

    // core-bypass: Fabric's item hook for the same thing; Forge never calls it
    public boolean allowNbtUpdateAnimation(Player player, InteractionHand hand, ItemStack oldStack, ItemStack newStack) {
        return false;
    }

    // core-bypass: Forge's item hook for resetting a dig when the held stack changes; Core has no counterpart
    public boolean shouldCauseBlockBreakReset(ItemStack oldStack, ItemStack newStack) {
        return oldStack.getItem() != newStack.getItem();
    }

    // core-bypass: Fabric's item hook for the same thing; Forge never calls it
    public boolean allowContinuingBlockBreaking(Player player, ItemStack oldStack, ItemStack newStack) {
        return oldStack.getItem() == newStack.getItem();
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        ArcHandheld.tooltip(stack, tooltip::add);
    }

    /** The enchantments on it are the chips at work; a glint would hide the model. */
    @Override
    public boolean isFoil(ItemStack stack) {
        return false;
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
