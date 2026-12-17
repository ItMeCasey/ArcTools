package com.itmecasey.arctools;

import com.itmecasey.arcdriller.Augments;
import com.itmecasey.arctools.menu.ToolSettingsMenu;
import com.itmecasey.arctools.script.KubeJsBridge;
import com.itmecasey.arctools.script.ModJsBridge;
import com.itmecasey.arctools.script.ToolApi;
import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations.Entry;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Everything the mod registers and wires up, through Barely Core. Nothing here may touch {@link ModContent}'s items or block
 * while it runs: they can only be built once the game opens its registries.
 */
public final class ArcTools {
    private static final List<String> ITEM_NAMES = names();

    private ArcTools() {
    }

    private static List<String> names() {
        List<String> names = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            names.add(kind.item);
        }
        names.addAll(List.of("arc_tool_head", "arc_tool_haft", "timber_upgrade", "vein_upgrade", "harvest_upgrade", "magnet_upgrade"));
        return names;
    }

    public static void init(Path gameDir) {
        List<Entry<Block>> blocks = new ArrayList<>();
        blocks.add(new Entry<>(ModContent.MODID, "lantern_light", id -> ModContent.LIGHT));
        BarelyCoreRegistrations.registerAll(Registries.BLOCK, blocks);

        List<Entry<Item>> items = new ArrayList<>();
        for (String name : ITEM_NAMES) {
            items.add(new Entry<>(ModContent.MODID, name, id -> ModContent.items().get(name)));
        }
        BarelyCoreRegistrations.registerAll(Registries.ITEM, items);

        List<Entry<DataComponentType<?>>> components = new ArrayList<>();
        components.add(new Entry<>(ModContent.MODID, "settings", id -> ModContent.SETTINGS));
        components.add(new Entry<>(ModContent.MODID, "filter", id -> ModContent.FILTER));
        BarelyCoreRegistrations.registerAll(Registries.DATA_COMPONENT_TYPE, components);

        List<Entry<SoundEvent>> sounds = new ArrayList<>();
        for (String name : List.of("cast", "reel", "hook", "fell", "vein", "harvest", "lantern_on", "lantern_off")) {
            sounds.add(new Entry<>(ModContent.MODID, name, id -> ModContent.sound(name)));
        }
        BarelyCoreRegistrations.registerAll(Registries.SOUND_EVENT, sounds);

        Menus.SETTINGS = BarelyCoreMenu.register(ModContent.MODID, "tool_settings", ByteBufCodecs.BOOL,
                (id, inventory, open) -> new ToolSettingsMenu(id, inventory));

        // the chips this mod adds are found by the Assembly Table through Arc Driller
        for (String augment : List.of("timber", "vein", "harvest", "magnet")) {
            Augments.register(augment, () -> ModContent.items().get(augment + "_upgrade"));
        }

        BarelyCoreTabs.register(ModContent.MODID, "main", Component.translatable("itemGroup.arctools"),
                () -> ModContent.item(Kind.PICKAXE), output -> ModContent.items().values().forEach(output::accept));

        BarelyCoreEvents.serverStarted(server -> ToolApi.read(new ScriptReads(server)));
        BarelyCoreEvents.serverStopping(server -> {
            ToolApi.read(null);
            Grapple.clear();
            Lanterns.clear();
            FishingLines.clear();
        });
        BarelyCoreEvents.serverTick(server -> {
            Grapple.tick(server);
            Lanterns.tick(server);
            FishingLines.tick(server);
        });

        if (BarelyCoreMods.isLoaded("modjs")) {
            ModJsBridge.install();
        }
        if (BarelyCoreMods.isLoaded("kubejs")) {
            KubeJsBridge.install(gameDir);
        }
    }
}
