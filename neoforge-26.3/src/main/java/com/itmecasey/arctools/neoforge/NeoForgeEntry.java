package com.itmecasey.arctools.neoforge;

import com.itmecasey.arctools.ArcTools;
import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Grapple;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.Mining;
import com.itmecasey.arctools.ModContent;
import com.itmecasey.arctools.client.ArcToolsClient;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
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
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.transfer.energy.ItemAccessEnergyHandler;

/**
 * NeoForge entry point. Registration, menus, events and the creative tab go through Barely Core in {@link ArcTools}; what is
 * left here has no Core counterpart: chip-sized energy, block drops and fishing catches.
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
            modBus.addListener(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers.class,
                    event -> event.registerEntityRenderer(net.minecraft.world.entity.EntityTypes.FISHING_BOBBER,
                            com.itmecasey.arctools.client.ArcBobberRenderer::new));
        }
        dev(client);
    }

    /** The self test and the client tour only exist in builds made with -PdevTools. */
    private static void dev(boolean client) {
        try {
            Class.forName("com.itmecasey.arctools.neoforge.dev.DevEntry").getMethod("install", boolean.class).invoke(null, client);
        } catch (ClassNotFoundException e) {
            if (System.getenv("MOD_SELFTEST") != null) {
                throw new IllegalStateException("MOD_SELFTEST is set but the self test is not in this build (run with -PdevTools)", e);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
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

    /** Auto-smelt, the filter and the Magnet chip, on whatever an Arc tool knocked loose. */
    private static void drops(BlockDropsEvent event) {
        ItemStack tool = event.getTool();
        Kind kind = Gear.kind(tool);
        if (kind == null || !kind.digs() || !(event.getBreaker() instanceof Player player)) {
            return;
        }
        event.getDrops().removeIf(drop -> {
            ItemStack stack = Gear.has(tool, "auto_smelt") ? Mining.smelted(event.getLevel(), drop.getItem()) : drop.getItem();
            if (!Gear.keeps(tool, stack)) {
                return true;
            }
            drop.setItem(stack);
            if (Gear.has(tool, "magnet")) {
                ItemStack rest = stack.copy();
                player.getInventory().add(rest);
                if (rest.isEmpty()) {
                    return true;
                }
                drop.setItem(rest);
            }
            return false;
        });
    }

    /** Auto-smelt on the rod cooks the catch. */
    private static void fished(ItemFishedEvent event) {
        Player player = event.getEntity();
        ItemStack rod = Gear.kind(player.getMainHandItem()) == Kind.ROD ? player.getMainHandItem() : player.getOffhandItem();
        if (Gear.kind(rod) == Kind.ROD && Gear.has(rod, "auto_smelt")
                && player.level() instanceof net.minecraft.server.level.ServerLevel level) {
            event.getDrops().replaceAll(drop -> Mining.smelted(level, drop));
        }
    }

    /** A grappling hook head saved by a server that stopped badly is not loaded back. */
    private static void joined(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() && event.getEntity().entityTags().contains(Grapple.TAG)) {
            event.setCanceled(true);
        }
    }
}
