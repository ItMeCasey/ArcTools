package com.itmecasey.arctools.neoforge;

import com.itmecasey.arctools.ArcTools;
import com.itmecasey.arctools.DevHook;
import com.itmecasey.arctools.Drops;
import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Grapple;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.ModContent;
import com.itmecasey.arctools.client.ArcToolsClient;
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
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;

/**
 * NeoForge entry point. Registration, menus, events and the creative tab go through Barely Core in {@link ArcTools}; what is
 * left here has no Core counterpart: chip-sized energy, block drops, fishing catches, entities loading from disk and the
 * bobber's renderer.
 */
@Mod(ModContent.MODID)
public final class NeoForgeEntry {
    public NeoForgeEntry(IEventBus modBus) {
        ArcTools.init(FMLPaths.GAMEDIR.get());
        modBus.addListener(NeoForgeEntry::capabilities);
        // core-bypass: block drops have no Core event
        NeoForge.EVENT_BUS.addListener(NeoForgeEntry::drops);
        // core-bypass: fishing catches have no Core event
        NeoForge.EVENT_BUS.addListener(NeoForgeEntry::fished);
        // core-bypass: entities loading from disk have no Core event
        NeoForge.EVENT_BUS.addListener(NeoForgeEntry::joined);
        boolean client = FMLEnvironment.getDist() == Dist.CLIENT;
        if (client) {
            ArcToolsClient.init();
            // core-bypass: Core registers block entity renderers, not entity renderers
            modBus.addListener(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers.class,
                    event -> event.registerEntityRenderer(net.minecraft.world.entity.EntityTypes.FISHING_BOBBER,
                            com.itmecasey.arctools.client.ArcBobberRenderer::new));
        }
        DevHook.install(client);
    }

    // core-bypass: held energy whose capacity follows the chips; BarelyCoreHeld only takes a fixed size
    private static void capabilities(RegisterCapabilitiesEvent event) {
        for (Kind kind : Kind.values()) {
            event.registerItem(Capabilities.Energy.ITEM,
                    (stack, access) -> new ItemAccessEnergyHandler(access, com.itmecasey.arcdriller.ModContent.ENERGY,
                            Gear.capacity(access.getResource().toStack()), 100_000, 0),
                    ModContent.item(kind));
        }
    }

    private static void drops(BlockDropsEvent event) {
        event.getDrops().removeIf(drop -> !Drops.knockedLoose(event.getLevel(), event.getBreaker(), event.getTool(), drop));
    }

    private static void fished(ItemFishedEvent event) {
        Drops.caught(event.getEntity(), event.getDrops());
    }

    private static void joined(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && Grapple.stale(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
