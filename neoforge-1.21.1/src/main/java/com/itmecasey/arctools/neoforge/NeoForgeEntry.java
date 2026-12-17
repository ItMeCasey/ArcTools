package com.itmecasey.arctools.neoforge;

import com.itmecasey.arctools.ArcTools;
import com.itmecasey.arctools.DevHook;
import com.itmecasey.arctools.Drops;
import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Grapple;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.ModContent;
import com.itmecasey.arcdriller.item.ArcDrillItem;
import com.itmecasey.arctools.client.ArcToolsClient;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.neoforged.neoforge.capabilities.Capabilities;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
// core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/**
 * NeoForge entry point. Registration, menus, events and the creative tab go through Barely Core in {@link ArcTools}; what is
 * left here has no Core counterpart: chip-sized energy, block drops, entities loading from disk, the bobber's renderer and the
 * tools' models.
 * The fishing catch is a mixin, because the drops of NeoForge's fishing event are a copy.
 */
@Mod(ModContent.MODID)
public final class NeoForgeEntry {
    public NeoForgeEntry(IEventBus modBus) {
        ArcTools.init(FMLPaths.GAMEDIR.get());
        modBus.addListener(NeoForgeEntry::capabilities);
        // core-bypass: block drops have no Core event
        NeoForge.EVENT_BUS.addListener(NeoForgeEntry::drops);
        // core-bypass: entities loading from disk have no Core event
        NeoForge.EVENT_BUS.addListener(NeoForgeEntry::joined);
        boolean client = FMLEnvironment.dist == Dist.CLIENT;
        if (client) {
            ArcToolsClient.init();
            NeoForgeModels.init(modBus);
            // core-bypass: Core registers block entity renderers, not entity renderers
            modBus.addListener(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers.class,
                    event -> event.registerEntityRenderer(net.minecraft.world.entity.EntityType.FISHING_BOBBER,
                            com.itmecasey.arctools.client.ArcBobberRenderer::new));
        }
        DevHook.install(client);
    }

    // core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
    private static void capabilities(RegisterCapabilitiesEvent event) {
        for (Kind kind : Kind.values()) {
            // core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
            event.registerItem(Capabilities.EnergyStorage.ITEM, (stack, context) -> energy(stack), ModContent.item(kind));
        }
    }

    // core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
    private static IEnergyStorage energy(ItemStack stack) {
        // core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
        return new IEnergyStorage() {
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

    private static void drops(BlockDropsEvent event) {
        event.getDrops().removeIf(drop -> !Drops.knockedLoose(event.getLevel(), event.getBreaker(), event.getTool(), drop));
    }

    private static void joined(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && Grapple.stale(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
