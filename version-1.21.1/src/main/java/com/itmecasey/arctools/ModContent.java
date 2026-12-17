package com.itmecasey.arctools;

import com.itmecasey.arcdriller.item.UpgradeChipItem;
import com.itmecasey.arctools.item.ArcAxeItem;
import com.itmecasey.arctools.item.ArcGrappleItem;
import com.itmecasey.arctools.item.ArcHoeItem;
import com.itmecasey.arctools.item.ArcLanternItem;
import com.itmecasey.arctools.item.ArcPickaxeItem;
import com.itmecasey.arctools.item.ArcRodItem;
import com.itmecasey.arctools.item.ArcShovelItem;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.Unbreakable;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Every item, the lantern's light block, the components and the sounds. */
public final class ModContent {
    public static final String MODID = "arctools";

    /**
     * This version has no item model component, so two kinds of stack carry a custom model data number for their model to read:
     * the copy the Assembly Table draws large, and the grappling hook's flying head.
     */
    public static final int PREVIEW_MODEL = 1;
    public static final int HEAD_MODEL = 2;

    /** What the player chose on a tool's settings page: setting name to value. */
    public static final DataComponentType<Map<String, Integer>> SETTINGS = DataComponentType.<Map<String, Integer>>builder()
            .persistent(Codec.unboundedMap(Codec.STRING, Codec.INT))
            .networkSynchronized(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.VAR_INT)).build();
    /** The nine item ids of the filter, "" for an empty place. */
    public static final DataComponentType<List<String>> FILTER = DataComponentType.<List<String>>builder()
            .persistent(Codec.STRING.listOf())
            .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(9))).build();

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
        ITEMS.put(Kind.PICKAXE.item, new ArcPickaxeItem(digger().attributes(PickaxeItem.createAttributes(Tiers.NETHERITE, 1.0F, -2.8F))));
        ITEMS.put(Kind.AXE.item, new ArcAxeItem(digger().attributes(AxeItem.createAttributes(Tiers.NETHERITE, 5.0F, -3.0F))));
        ITEMS.put(Kind.SHOVEL.item, new ArcShovelItem(digger().attributes(ShovelItem.createAttributes(Tiers.NETHERITE, 1.5F, -3.0F))));
        ITEMS.put(Kind.HOE.item, new ArcHoeItem(digger().attributes(HoeItem.createAttributes(Tiers.NETHERITE, -4.0F, 0.0F))));
        ITEMS.put(Kind.GRAPPLE.item, new ArcGrappleItem(tool()));
        ITEMS.put(Kind.ROD.item, new ArcRodItem(tool()));
        ITEMS.put(Kind.LANTERN.item, new ArcLanternItem(tool()));
        for (String part : PARTS) {
            ITEMS.put(part, new Item(new Item.Properties()));
        }
        CHIPS.forEach((augment, levels) -> {
            String name = augment + "_upgrade";
            ITEMS.put(name, new UpgradeChipItem(new Item.Properties().stacksTo(levels), augment));
        });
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

    private static Item.Properties tool() {
        return new Item.Properties().stacksTo(1);
    }

    private static Item.Properties digger() {
        return tool().component(DataComponents.UNBREAKABLE, new Unbreakable(true));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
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
