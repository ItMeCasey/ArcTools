package com.itmecasey.arctools;

import com.itmecasey.arcdriller.item.UpgradeChipItem;
import com.itmecasey.arctools.item.ArcDiggerItem;
import com.itmecasey.arctools.item.ArcGrappleItem;
import com.itmecasey.arctools.item.ArcLanternItem;
import com.itmecasey.arctools.item.ArcRodItem;
import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;

/** Every item, the lantern's light block, the components and the sounds. */
public final class ModContent {
    public static final String MODID = "arctools";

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
            .setId(ResourceKey.create(Registries.BLOCK, id("lantern_light")))
            .replaceable().strength(-1.0F, 3600000.8F).noLootTable().noOcclusion().noCollision()
            .pushReaction(PushReaction.DESTROY)
            .lightLevel(state -> state.getValue(LanternLightBlock.LEVEL)));

    public static final List<String> PARTS = List.of("arc_tool_head", "arc_tool_haft");

    static {
        ITEMS.put(Kind.PICKAXE.item, new ArcDiggerItem(digger(Kind.PICKAXE).pickaxe(ToolMaterial.NETHERITE, 1.0F, -2.8F), Kind.PICKAXE));
        ITEMS.put(Kind.AXE.item, new ArcDiggerItem(digger(Kind.AXE).axe(ToolMaterial.NETHERITE, 5.0F, -3.0F), Kind.AXE));
        ITEMS.put(Kind.SHOVEL.item, new ArcDiggerItem(digger(Kind.SHOVEL).shovel(ToolMaterial.NETHERITE, 1.5F, -3.0F), Kind.SHOVEL));
        ITEMS.put(Kind.HOE.item, new ArcDiggerItem(digger(Kind.HOE).hoe(ToolMaterial.NETHERITE, -4.0F, 0.0F), Kind.HOE));
        ITEMS.put(Kind.GRAPPLE.item, new ArcGrappleItem(tool(Kind.GRAPPLE)));
        ITEMS.put(Kind.ROD.item, new ArcRodItem(tool(Kind.ROD)));
        ITEMS.put(Kind.LANTERN.item, new ArcLanternItem(tool(Kind.LANTERN)));
        for (String part : PARTS) {
            ITEMS.put(part, new Item(itemProps(part)));
        }
        CHIPS.forEach((augment, levels) -> {
            String name = augment + "_upgrade";
            ITEMS.put(name, new UpgradeChipItem(itemProps(name).stacksTo(levels), augment));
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

    private static Item.Properties tool(Kind kind) {
        return itemProps(kind.item).stacksTo(1);
    }

    private static Item.Properties digger(Kind kind) {
        return tool(kind).component(DataComponents.UNBREAKABLE, Unit.INSTANCE);
    }

    private static Item.Properties itemProps(String name) {
        return new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id(name)));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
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
