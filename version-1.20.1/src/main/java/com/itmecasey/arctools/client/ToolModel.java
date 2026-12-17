package com.itmecasey.arctools.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.ModContent;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * A tool's model with its chips on it. This version has no item definition files, so the item's model is wrapped: for each
 * stack it returns the base model joined with the part of every fitted chip at its level (and the rod's bobber while the rod
 * is not cast, the large copies for the Assembly Table's picture, or the flying head for a grappling hook that is out). Each
 * loader adds {@link #pieces()} to the models it bakes and wraps every tool's model with {@link #wrap}. Dropped or framed, where
 * the full model is too heavy to draw many times, a tool is drawn as its flat icon with one sheet per fitted chip.
 */
public final class ToolModel implements BakedModel {
    /**
     * Tint indexes from here up are written by scripts/make_assets_1_20_1.py: the low bit marks a face that glows, the rest
     * is one more than the index of its element's rotation in {@code arc_rotations.json}, or 0 for none.
     */
    private static final int MARKED = 1000;
    private static final int FULL_BRIGHT = 0x00F000F0;
    private static List<float[]> rotations;

    private static final ResourceLocation HEAD = ModContent.id("item/arc_grapple_head");
    private static final ResourceLocation BOBBER = ModContent.id("item/arc_fishing_rod_bobber");

    /** Every model file the tools are drawn from, apart from the items' own. */
    public static List<ResourceLocation> pieces() {
        List<ResourceLocation> ids = new ArrayList<>(List.of(HEAD, BOBBER));
        for (Kind kind : Kind.values()) {
            ids.add(ModContent.id("item/preview/" + kind.item));
            ids.add(ModContent.id("item/icon/" + kind.item));
            for (String chip : kind.slots) {
                for (int tier = 1; tier <= levels(chip); tier++) {
                    ids.add(piece(kind, chip, tier, false));
                    ids.add(piece(kind, chip, tier, true));
                    ids.add(sheet(kind, chip, tier));
                }
            }
        }
        return ids;
    }

    private static int levels(String chip) {
        return switch (chip) {
            case "silk_touch", "auto_smelt", "harvest", "magnet" -> 1;
            default -> 5;
        };
    }

    private static ResourceLocation piece(Kind kind, String chip, int tier, boolean preview) {
        return ModContent.id("item/" + (preview ? "preview/" : "") + "augment/" + kind.item + "/" + chip + "_" + tier);
    }

    /** A chip's sheet of the flat icon. */
    private static ResourceLocation sheet(Kind kind, String chip, int tier) {
        return ModContent.id("item/icon/" + kind.item + "/" + chip + "_" + tier);
    }

    /** The tool whose item model has this path, or null. */
    public static Kind byItem(String path) {
        for (Kind kind : Kind.values()) {
            if (kind.item.equals(path)) {
                return kind;
            }
        }
        return null;
    }

    /** Wraps a tool's baked model; {@code lookup} gives the baked model of each of {@link #pieces()}. */
    public static BakedModel wrap(Kind kind, BakedModel base, Function<ResourceLocation, BakedModel> lookup) {
        return new ToolModel(kind, base, lookup);
    }

    /** The model to draw in this display context; Forge asks the model itself, Fabric asks from a mixin. */
    public static BakedModel forContext(BakedModel model, ItemDisplayContext context) {
        if (model instanceof Joined joined && joined.flat != null
                && (context == ItemDisplayContext.GROUND || context == ItemDisplayContext.FIXED)) {
            return joined.flat;
        }
        return model;
    }

    /** Each entry: axis, angle in degrees, then the origin in model units. */
    private static synchronized List<float[]> rotations() {
        if (rotations == null) {
            List<float[]> read = new ArrayList<>();
            try (InputStream in = ToolModel.class.getResourceAsStream("/assets/arctools/arc_rotations.json")) {
                if (in == null) {
                    throw new IllegalStateException("arc_rotations.json is missing from the jar");
                }
                for (var entry : JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonArray()) {
                    JsonArray r = entry.getAsJsonArray();
                    read.add(new float[] {"xyz".indexOf(r.get(0).getAsString()), r.get(1).getAsFloat(),
                            r.get(2).getAsFloat(), r.get(3).getAsFloat(), r.get(4).getAsFloat()});
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            rotations = read;
        }
        return rotations;
    }

    /** Puts back what this version's model format cannot say: an element's rotation and that it glows. */
    private static BakedQuad finished(BakedQuad quad) {
        int code = quad.getTintIndex() - MARKED;
        if (code < 0) {
            return quad;
        }
        boolean glows = (code & 1) != 0;
        int index = (code >> 1) - 1;
        int[] vertices = quad.getVertices().clone();
        int stride = vertices.length / 4;
        Direction facing = quad.getDirection();
        if (index >= 0) {
            float[] rotation = rotations().get(index);
            int axis = (int) rotation[0];
            int a = (axis + 1) % 3;
            int b = (axis + 2) % 3;
            double radians = Math.toRadians(rotation[1]);
            float cos = (float) Math.cos(radians);
            float sin = (float) Math.sin(radians);
            float[][] corners = new float[4][3];
            for (int i = 0; i < 4; i++) {
                int at = i * stride;
                float[] p = corners[i];
                for (int c = 0; c < 3; c++) {
                    p[c] = Float.intBitsToFloat(vertices[at + c]);
                }
                float da = p[a] - rotation[2 + a] / 16.0F;
                float db = p[b] - rotation[2 + b] / 16.0F;
                p[a] = rotation[2 + a] / 16.0F + da * cos - db * sin;
                p[b] = rotation[2 + b] / 16.0F + da * sin + db * cos;
                for (int c = 0; c < 3; c++) {
                    vertices[at + c] = Float.floatToRawIntBits(p[c]);
                }
                if (stride > 7) {
                    // a normal baked in for the old corners no longer holds; with none, the face's direction is used
                    vertices[at + 7] = 0;
                }
            }
            float ax = corners[2][0] - corners[0][0], ay = corners[2][1] - corners[0][1], az = corners[2][2] - corners[0][2];
            float bx = corners[3][0] - corners[1][0], by = corners[3][1] - corners[1][1], bz = corners[3][2] - corners[1][2];
            float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
            if (nx != 0 || ny != 0 || nz != 0) {
                facing = Direction.getNearest(nx, ny, nz);
            }
        }
        if (glows) {
            for (int i = 0; i < 4; i++) {
                vertices[i * stride + 6] = FULL_BRIGHT;
            }
            return new EmissiveQuad(vertices, facing, quad.getSprite());
        }
        return new BakedQuad(vertices, -1, facing, quad.getSprite(), quad.isShade());
    }

    private final Kind kind;
    private final BakedModel base;
    private final Function<ResourceLocation, BakedModel> lookup;
    private final Map<String, BakedModel> cache = new HashMap<>();
    private final ItemOverrides overrides = new ItemOverrides() {
        @Nullable
        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            return forStack(stack, entity);
        }
    };

    private ToolModel(Kind kind, BakedModel base, Function<ResourceLocation, BakedModel> lookup) {
        this.kind = kind;
        this.base = base;
        this.lookup = lookup;
    }

    /** Whether this stack is the rod a player has a bobber out from, by the rule of vanilla's own "cast" model. */
    private boolean cast(ItemStack stack, @Nullable LivingEntity entity) {
        if (kind != Kind.ROD || !(entity instanceof Player player) || player.fishing == null) {
            return false;
        }
        boolean main = player.getMainHandItem() == stack;
        boolean off = player.getOffhandItem() == stack && !(player.getMainHandItem().getItem() instanceof FishingRodItem);
        return main || off;
    }

    private BakedModel forStack(ItemStack stack, @Nullable LivingEntity entity) {
        if (stack.hasTag() && stack.getTag().getBoolean(ModContent.HEAD_TAG)) {
            return cache.computeIfAbsent("head", k -> new Joined(List.of(lookup.apply(HEAD)), null));
        }
        boolean preview = stack.hasTag() && stack.getTag().getInt("CustomModelData") == 1;
        boolean cast = cast(stack, entity);
        Map<String, Integer> fitted = com.itmecasey.arcdriller.ModContent.AUGMENTS.getOrDefault(stack, Map.of());
        StringBuilder key = new StringBuilder(preview ? "p" : cast ? "c" : "h");
        for (String chip : kind.slots) {
            key.append(tier(fitted, chip));
        }
        return cache.computeIfAbsent(key.toString(), k -> {
            List<BakedModel> parts = new ArrayList<>();
            parts.add(preview ? lookup.apply(ModContent.id("item/preview/" + kind.item)) : base);
            if (kind == Kind.ROD && !preview && !cast) {
                parts.add(lookup.apply(BOBBER));
            }
            for (String chip : kind.slots) {
                int tier = tier(fitted, chip);
                if (tier > 0) {
                    parts.add(lookup.apply(piece(kind, chip, tier, preview)));
                }
            }
            return new Joined(parts, preview ? null : flat(fitted));
        });
    }

    private Joined flat(Map<String, Integer> fitted) {
        List<BakedModel> sheets = new ArrayList<>();
        sheets.add(lookup.apply(ModContent.id("item/icon/" + kind.item)));
        for (String chip : kind.slots) {
            int tier = tier(fitted, chip);
            if (tier > 0) {
                sheets.add(lookup.apply(sheet(kind, chip, tier)));
            }
        }
        return new Joined(sheets, null);
    }

    private static int tier(Map<String, Integer> fitted, String chip) {
        return Math.max(0, Math.min(levels(chip), fitted.getOrDefault(chip, 0)));
    }

    /** The pieces drawn together, with the first one's look and transforms. */
    private static final class Joined implements BakedModel {
        private final List<BakedModel> parts;
        final Joined flat;
        private List<BakedQuad> quads;

        Joined(List<BakedModel> parts, @Nullable Joined flat) {
            this.parts = parts;
            this.flat = flat;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            if (side != null) {
                return List.of();
            }
            if (quads == null) {
                List<BakedQuad> all = new ArrayList<>();
                for (BakedModel part : parts) {
                    for (BakedQuad quad : part.getQuads(state, null, random)) {
                        all.add(finished(quad));
                    }
                }
                quads = all;
            }
            return quads;
        }

        /**
         * Forge asks the model for its transform and draws what comes back. Declared without @Override: the method exists on
         * baked models only on Forge.
         */
        // core-bypass: Forge's per-context baked model hook; Core has no model hook
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
            BakedModel drawn = forContext(this, context);
            drawn.getTransforms().getTransform(context).apply(leftHand, pose);
            return drawn;
        }

        @Override
        public boolean useAmbientOcclusion() {
            return parts.get(0).useAmbientOcclusion();
        }

        @Override
        public boolean isGui3d() {
            return parts.get(0).isGui3d();
        }

        @Override
        public boolean usesBlockLight() {
            return parts.get(0).usesBlockLight();
        }

        @Override
        public boolean isCustomRenderer() {
            return false;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return parts.get(0).getParticleIcon();
        }

        @Override
        public ItemTransforms getTransforms() {
            return parts.get(0).getTransforms();
        }

        @Override
        public ItemOverrides getOverrides() {
            return ItemOverrides.EMPTY;
        }
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
        return base.getQuads(state, side, random);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return base.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return base.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return base.usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return base.getParticleIcon();
    }

    @Override
    public ItemTransforms getTransforms() {
        return base.getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return overrides;
    }
}
