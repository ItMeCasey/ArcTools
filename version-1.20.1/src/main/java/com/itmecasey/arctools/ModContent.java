package com.itmecasey.arctools;

import com.itmecasey.arcdriller.StackData;
import com.itmecasey.arcdriller.item.UpgradeChipItem;
import com.itmecasey.arctools.item.ArcAxeItem;
import com.itmecasey.arctools.item.ArcGrappleItem;
import com.itmecasey.arctools.item.ArcHoeItem;
import com.itmecasey.arctools.item.ArcLanternItem;
import com.itmecasey.arctools.item.ArcPickaxeItem;
import com.itmecasey.arctools.item.ArcRodItem;
import com.itmecasey.arctools.item.ArcShovelItem;
import com.mojang.serialization.Codec;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Every item, the lantern's light block, what the tools keep in their NBT and the sounds. */
public final class ModContent {
    public static final String MODID = "arctools";

    /** What the player chose on a tool's settings page: setting name to value. This version has no data components. */
    public static final StackData<Map<String, Integer>> SETTINGS = new StackData<>("arctools_settings", Codec.unboundedMap(Codec.STRING, Codec.INT));
    /** The nine item ids of the filter, "" for an empty place. */
    public static final StackData<List<String>> FILTER = new StackData<>("arctools_filter", Codec.STRING.listOf());
    /** Marks the stack a flying grappling hook's display entity shows, so it is drawn as the hook's head. */
    public static final String HEAD_TAG = "arctools_head";

    public static final List<String> SOUND_NAMES = List.of("cast", "reel", "hook", "fell", "vein", "harvest", "lantern_on", "lantern_off");
    /** The chips this mod adds, with the most levels each has. */
    public static final Map<String, Integer> CHIPS = chips();

    private static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<>();
    private static final Map<String, Item> ITEMS = new LinkedHashMap<>();

    static {
        SOUND_NAMES.forEach(name -> SOUNDS.put(name, SoundEvent.createVariableRangeEvent(id(name))));
    }

    public static final LanternLightBlock LIGHT = new LanternLightBlock(BlockBehaviour.Properties.of()
            .replaceable().strength(-1.0F, 3600000.8F).noLootTable().noOcclusion().noCollission()
            .pushReaction(PushReaction.DESTROY)
            .lightLevel(state -> state.getValue(LanternLightBlock.LEVEL)));

    public static final List<String> PARTS = List.of("arc_tool_head", "arc_tool_haft");

    static {
        ITEMS.put(Kind.PICKAXE.item, new ArcPickaxeItem(new Item.Properties()));
        ITEMS.put(Kind.AXE.item, new ArcAxeItem(new Item.Properties()));
        ITEMS.put(Kind.SHOVEL.item, new ArcShovelItem(new Item.Properties()));
        ITEMS.put(Kind.HOE.item, new ArcHoeItem(new Item.Properties()));
        ITEMS.put(Kind.GRAPPLE.item, new ArcGrappleItem(new Item.Properties().stacksTo(1)));
        ITEMS.put(Kind.ROD.item, new ArcRodItem(new Item.Properties().stacksTo(1)));
        ITEMS.put(Kind.LANTERN.item, new ArcLanternItem(new Item.Properties().stacksTo(1)));
        for (String part : PARTS) {
            ITEMS.put(part, new Item(new Item.Properties()));
        }
        CHIPS.forEach((augment, levels) -> ITEMS.put(augment + "_upgrade", new UpgradeChipItem(new Item.Properties().stacksTo(levels), augment)));
    }

    private ModContent() {
    }

    private static Map<String, Integer> chips() {
        Map<String, Integer> out = new LinkedHashMap<>();
        out.put("timber", 5);
        out.put("vein", 5);
        out.put("harvest", 1);
        out.put("magnet", 1);
        return out;
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }

    public static SoundEvent sound(String name) {
        return SOUNDS.get(name);
    }

    public static Map<String, Item> items() {
        return ITEMS;
    }

    public static Item item(Kind kind) {
        return ITEMS.get(kind.item);
    }
}
