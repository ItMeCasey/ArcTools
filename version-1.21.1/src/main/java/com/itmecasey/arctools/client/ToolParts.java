package com.itmecasey.arctools.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.arctools.ModContent;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockElementRotation;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import org.slf4j.LoggerFactory;

/**
 * Bakes the model files in {@code assets/arctools/tool_models}. They are ordinary item models, except that their elements turn
 * by any angle and can glow ({@code light_emission}); this version's face baker handles the angles and only its JSON reader
 * refuses them, so the elements are read here and baked with the game's own {@link FaceBakery}. One of these lives as long as
 * the wrapped item model, so a resource reload starts over.
 */
final class ToolParts {
    private static final int VERTEX_INTS = 8;
    private static final int LIGHT_INT = 6;

    private final FaceBakery bakery = new FaceBakery();
    private final Map<String, BakedModel> parts = new HashMap<>();

    /** The baked model of one file, named like {@code item/augment/arc_axe/timber_2}; one that cannot be read draws nothing. */
    BakedModel get(String path) {
        return parts.computeIfAbsent(path, this::load);
    }

    private BakedModel load(String path) {
        try {
            return bake(read(path));
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("ArcTools").error("Could not bake the tool model {}", path, e);
            return new Part(List.of(), ItemTransforms.NO_TRANSFORMS, sprite(ResourceLocation.withDefaultNamespace("missingno")));
        }
    }

    /** The file's JSON with what it takes from its parent filled in: the parent's elements, textures and display entries. */
    private static JsonObject read(String path) throws IOException {
        JsonObject json;
        try (Reader reader = Minecraft.getInstance().getResourceManager().openAsReader(ModContent.id("tool_models/" + path + ".json"))) {
            json = JsonParser.parseReader(reader).getAsJsonObject();
        }
        if (!json.has("parent")) {
            return json;
        }
        JsonObject merged = read(ResourceLocation.parse(json.remove("parent").getAsString()).getPath());
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            JsonElement inherited = merged.get(entry.getKey());
            if (inherited != null && inherited.isJsonObject() && entry.getValue().isJsonObject()) {
                JsonObject both = inherited.getAsJsonObject();
                entry.getValue().getAsJsonObject().entrySet().forEach(own -> both.add(own.getKey(), own.getValue()));
            } else {
                merged.add(entry.getKey(), entry.getValue());
            }
        }
        return merged;
    }

    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    private BakedModel bake(JsonObject json) {
        JsonObject textures = json.getAsJsonObject("textures");
        List<BakedQuad> quads = new ArrayList<>();
        if (json.has("elements")) {
            for (JsonElement entry : json.getAsJsonArray("elements")) {
                element(entry.getAsJsonObject(), textures, quads);
            }
        }
        JsonObject rest = json.deepCopy();
        rest.remove("elements");
        ItemTransforms transforms = BlockModel.fromString(rest.toString()).getTransforms();
        TextureAtlasSprite particle = sprite(ResourceLocation.parse(textures.get("particle").getAsString()));
        return new Part(List.copyOf(quads), transforms, particle);
    }

    private void element(JsonObject element, JsonObject textures, List<BakedQuad> quads) {
        BlockElementRotation rotation = null;
        if (element.has("rotation")) {
            JsonObject turn = element.getAsJsonObject("rotation");
            float angle = turn.get("angle").getAsFloat();
            if (angle != 0.0F) {
                rotation = new BlockElementRotation(vector(turn.getAsJsonArray("origin")).mul(0.0625F),
                        Direction.Axis.byName(turn.get("axis").getAsString()), angle, turn.has("rescale") && turn.get("rescale").getAsBoolean());
            }
        }
        boolean shade = !element.has("shade") || element.get("shade").getAsBoolean();
        int glow = element.has("light_emission") ? element.get("light_emission").getAsInt() : 0;
        for (Map.Entry<String, JsonElement> entry : element.getAsJsonObject("faces").entrySet()) {
            Direction side = Direction.byName(entry.getKey().toLowerCase(Locale.ROOT));
            JsonObject face = entry.getValue().getAsJsonObject();
            JsonArray uv = face.getAsJsonArray("uv");
            float[] uvs = {uv.get(0).getAsFloat(), uv.get(1).getAsFloat(), uv.get(2).getAsFloat(), uv.get(3).getAsFloat()};
            String name = face.get("texture").getAsString();
            String texture = name.startsWith("#") ? textures.get(name.substring(1)).getAsString() : name;
            BlockElementFace spec = new BlockElementFace(null, face.has("tintindex") ? face.get("tintindex").getAsInt() : -1, name,
                    new BlockFaceUV(uvs, face.has("rotation") ? face.get("rotation").getAsInt() : 0));
            BakedQuad quad = bakery.bakeQuad(vector(element.getAsJsonArray("from")), vector(element.getAsJsonArray("to")), spec,
                    sprite(ResourceLocation.parse(texture)), side, BlockModelRotation.X0_Y0, rotation, shade);
            if (glow > 0) {
                int[] vertices = quad.getVertices().clone();
                for (int i = LIGHT_INT; i < vertices.length; i += VERTEX_INTS) {
                    vertices[i] = glow << 4 | glow << 20;
                }
                quad = new GlowQuad(quad, vertices, glow);
            }
            quads.add(quad);
        }
    }

    private static Vector3f vector(JsonArray values) {
        return new Vector3f(values.get(0).getAsFloat(), values.get(1).getAsFloat(), values.get(2).getAsFloat());
    }

    @SuppressWarnings("deprecation") // Forge and NeoForge have their own versions; Fabric does not, and this class is shared
    private record Part(List<BakedQuad> quads, ItemTransforms transforms, TextureAtlasSprite particle) implements BakedModel {
        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            return side == null ? quads : List.of();
        }

        @Override
        public boolean useAmbientOcclusion() {
            return false;
        }

        @Override
        public boolean isGui3d() {
            return true;
        }

        @Override
        public boolean usesBlockLight() {
            return true;
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return particle;
        }

        @Override
        public ItemTransforms getTransforms() {
            return transforms;
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }
}
