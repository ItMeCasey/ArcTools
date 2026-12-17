package com.itmecasey.arctools.fabric;

import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arctools.ArcTools;
import com.itmecasey.arctools.DevHook;
import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.ModContent;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.ModInitializer;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.ItemStack;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import team.reborn.energy.api.EnergyStorage;

/**
 * Fabric entry point. Registration, menus, events and the creative tab go through Barely Core in {@link ArcTools}; what is
 * left here has no Core counterpart: chip-sized energy. Block drops, fishing catches, the rod counting as a fishing rod and
 * hook heads loading from disk and the tools' glowing, flat and full models are mixins or set up in the client entry.
 */
public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        ArcTools.init(FabricLoader.getInstance().getGameDir());
        // core-bypass: held energy whose capacity follows the chips; Core has registered the items by now
        for (Kind kind : Kind.values()) {
            EnergyStorage.ITEM.registerForItems((stack, context) -> new ToolEnergy(context), ModContent.item(kind)); // core-bypass: held energy
        }
        DevHook.install(FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT);
    }

    /** A tool's charge, held in its own NBT and changed through the item context so a cancelled transfer undoes it. */
    private static final class ToolEnergy implements EnergyStorage { // core-bypass: held energy
        private final ContainerItemContext context; // core-bypass: held energy

        ToolEnergy(ContainerItemContext context) { // core-bypass: held energy
            this.context = context;
        }

        /** The stack in the slot, or null once it is no longer one of the tools. */
        private ItemStack stack() {
            ItemStack stack = context.getItemVariant().toStack(1);
            return Gear.kind(stack) == null ? null : stack;
        }

        @Override
        public long insert(long wanted, TransactionContext transaction) { // core-bypass: held energy
            ItemStack stack = stack();
            if (stack == null || wanted <= 0) {
                return 0;
            }
            int stored = ArcDrillItem.energy(stack);
            int accepted = (int) Math.max(0, Math.min(wanted, Math.min(100_000, Gear.capacity(stack) - stored)));
            if (accepted <= 0) {
                return 0;
            }
            ArcDrillItem.setEnergy(stack, stored + accepted);
            return context.exchange(ItemVariant.of(stack), 1, transaction) == 1 ? accepted : 0; // core-bypass: held energy
        }

        @Override
        public long extract(long wanted, TransactionContext transaction) { // core-bypass: held energy
            return 0;
        }

        @Override
        public boolean supportsExtraction() {
            return false;
        }

        @Override
        public long getAmount() {
            ItemStack stack = stack();
            return stack == null ? 0 : ArcDrillItem.energy(stack) * context.getAmount();
        }

        @Override
        public long getCapacity() {
            ItemStack stack = stack();
            return stack == null ? 0 : Gear.capacity(stack) * context.getAmount();
        }
    }
}
