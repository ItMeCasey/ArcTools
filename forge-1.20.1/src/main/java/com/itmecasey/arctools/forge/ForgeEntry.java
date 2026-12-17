package com.itmecasey.arctools.forge;

import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arctools.ArcTools;
import com.itmecasey.arctools.DevHook;
import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.ModContent;
import com.itmecasey.arctools.client.ArcBobberRenderer;
import com.itmecasey.arctools.client.ArcToolsClient;
import com.itmecasey.arctools.client.ToolModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
// core-bypass: per-stack baked item models; Core has no model loading hook
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.common.MinecraftForge;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.minecraftforge.common.capabilities.Capability;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.minecraftforge.common.capabilities.ForgeCapabilities;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.minecraftforge.common.capabilities.ICapabilityProvider;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.minecraftforge.common.util.LazyOptional;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

/**
 * Forge entry point. Registration, menus, events and the creative tab go through Barely Core in {@link ArcTools}; what is
 * left here has no Core counterpart: chip-sized energy, the bobber's renderer and the tools' models. Block drops, fishing
 * catches and hook heads loading from disk are mixins.
 */
@Mod(ModContent.MODID)
public final class ForgeEntry {
    public ForgeEntry() {
        ArcTools.init(FMLPaths.GAMEDIR.get());
        // core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
        MinecraftForge.EVENT_BUS.addGenericListener(ItemStack.class, ForgeEntry::attach);
        boolean client = FMLEnvironment.dist == Dist.CLIENT;
        if (client) {
            Client.install(FMLJavaModLoadingContext.get().getModEventBus());
        }
        DevHook.install(client);
    }

    private static final class Client {
        static void install(IEventBus bus) {
            ArcToolsClient.init();
            // core-bypass: Core registers block entity renderers, not entity renderers
            bus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                    event.registerEntityRenderer(EntityType.FISHING_BOBBER, ArcBobberRenderer::new));
            // core-bypass: per-stack baked item models; Core has no model loading hook
            bus.addListener((ModelEvent.RegisterAdditional event) -> ToolModel.pieces().forEach(event::register));
            // core-bypass: per-stack baked item models; Core has no model loading hook
            bus.addListener((ModelEvent.ModifyBakingResult event) -> {
                var models = event.getModels();
                for (Kind kind : Kind.values()) {
                    models.computeIfPresent(new ModelResourceLocation(ModContent.id(kind.item), "inventory"),
                            (key, model) -> ToolModel.wrap(kind, model, models::get));
                }
            });
        }
    }

    private static void attach(AttachCapabilitiesEvent<ItemStack> event) {
        ItemStack stack = event.getObject();
        if (Gear.kind(stack) != null) {
            // core-bypass: held energy whose capacity follows the chips
            LazyOptional<IEnergyStorage> value = LazyOptional.of(() -> energy(stack));
            event.addCapability(ModContent.id("energy"), new ICapabilityProvider() {
                @Override
                public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) { // core-bypass: held energy
                    return ForgeCapabilities.ENERGY.orEmpty(capability, value);
                }
            });
        }
    }

    // core-bypass: held energy whose capacity follows the chips
    private static IEnergyStorage energy(ItemStack stack) {
        return new IEnergyStorage() { // core-bypass: held energy whose capacity follows the chips
            @Override
            public int receiveEnergy(int amount, boolean simulate) {
                int stored = ArcDrillItem.energy(stack);
                int taken = Math.max(0, Math.min(amount, Math.min(100_000, getMaxEnergyStored() - stored)));
                if (taken > 0 && !simulate) {
                    ArcDrillItem.setEnergy(stack, stored + taken);
                }
                return taken;
            }

            @Override
            public int extractEnergy(int amount, boolean simulate) {
                return 0;
            }

            @Override
            public int getEnergyStored() {
                return ArcDrillItem.energy(stack);
            }

            @Override
            public int getMaxEnergyStored() {
                return Gear.capacity(stack);
            }

            @Override
            public boolean canExtract() {
                return false;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        };
    }
}
