package com.itmecasey.arctools.client;

import com.itmecasey.arctools.Gear;
import com.itmecasey.arctools.Kind;
import com.itmecasey.arctools.ModContent;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransform;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * A tool's model with its chips on it. This version has no item definition files, so the item's model is wrapped, and for each
 * stack it returns the tool's model joined with the part of every fitted chip at its level.
 *
 * <p>Dropped or framed, where the full model is too heavy to draw many times, a tool is drawn as its flat icon with one sheet
 * per fitted chip; see {@link #forContext}. The parts are baked by {@link ToolParts}; each loader wraps the seven item models
 * with {@link #wrap}.
 */
@SuppressWarnings("deprecation") // Forge and NeoForge have their own versions; Fabric does not, and this class is shared
public final class ToolModel implements BakedModel {
    /** An item display draws with no display context, which this version's model files cannot give a transform for. */
    private static final ItemTransform HEAD_IN_THE_WORLD = new ItemTransform(new Vector3f(), new Vector3f(),
            new Vector3f(0.5F, 0.5F, 0.5F));

    /** The model to draw in this display context; Forge and NeoForge ask the model itself, Fabric asks from a mixin. */
    public static BakedModel forContext(BakedModel model, ItemDisplayContext context) {
        boolean world = context == ItemDisplayContext.GROUND || context == ItemDisplayContext.FIXED;
        return world && model instanceof Joined joined && joined.flat != null ? joined.flat : model;
    }

    /** The wrapped model if this is one of the tools' item models, the model itself otherwise. */
    public static BakedModel wrap(ResourceLocation item, BakedModel base) {
        for (Kind kind : Kind.values()) {
            if (item.equals(ModContent.id(kind.item))) {
                return new ToolModel(kind, base);
            }
        }
        return base;
    }

    private final Kind kind;
    private final BakedModel base;
    private final ToolParts parts = new ToolParts();
    private final Map<String, BakedModel> cache = new HashMap<>();
    private final ItemOverrides overrides = new ItemOverrides() {
        @Nullable
        @Override
        public BakedModel resolve(BakedModel model, ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity, int seed) {
            return forStack(stack, entity);
        }
    };

    private ToolModel(Kind kind, BakedModel base) {
        this.kind = kind;
        this.base = base;
    }

    /** Vanilla's rule for a rod whose bobber is out. */
    private static boolean cast(ItemStack stack, @Nullable LivingEntity entity) {
        if (!(entity instanceof Player player) || player.fishing == null) {
            return false;
        }
        return player.getMainHandItem() == stack
                || player.getOffhandItem() == stack && !(player.getMainHandItem().getItem() instanceof FishingRodItem);
    }

    private BakedModel forStack(ItemStack stack, @Nullable LivingEntity entity) {
        CustomModelData marker = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        int look = marker == null ? 0 : marker.value();
        if (kind == Kind.GRAPPLE && look == ModContent.HEAD_MODEL) {
            return cache.computeIfAbsent("head", k -> head());
        }
        boolean preview = look == ModContent.PREVIEW_MODEL;
        boolean bobber = kind == Kind.ROD && !preview && !cast(stack, entity);
        Map<String, Integer> fitted = Gear.fitted(stack);
        StringBuilder key = new StringBuilder(preview ? "p" : bobber ? "b" : "h");
        for (String chip : kind.slots) {
            key.append('.').append(level(fitted, chip));
        }
        return cache.computeIfAbsent(key.toString(), k -> {
            String folder = preview ? "item/preview/" : "item/";
            List<BakedModel> pieces = new ArrayList<>();
            pieces.add(parts.get(folder + kind.item));
            if (bobber) {
                pieces.add(parts.get("item/arc_fishing_rod_bobber"));
            }
            for (String chip : kind.slots) {
                int level = level(fitted, chip);
                if (level > 0) {
                    pieces.add(parts.get(folder + "augment/" + kind.item + "/" + chip + "_" + level));
                }
            }
            return new Joined(pieces, pieces.get(0).getTransforms(), preview ? null : flat(fitted));
        });
    }

    private Joined flat(Map<String, Integer> fitted) {
        List<BakedModel> sheets = new ArrayList<>();
        sheets.add(parts.get("item/icon/" + kind.item));
        for (String chip : kind.slots) {
            int level = level(fitted, chip);
            if (level > 0) {
                sheets.add(parts.get("item/icon/" + kind.item + "/" + chip + "_" + level));
            }
        }
        return new Joined(sheets, sheets.get(0).getTransforms(), null);
    }

    private Joined head() {
        BakedModel head = parts.get("item/arc_grapple_head");
        ItemTransforms transforms = new ItemTransforms(head.getTransforms()) {
            @Override
            public ItemTransform getTransform(ItemDisplayContext context) {
                return context == ItemDisplayContext.NONE ? HEAD_IN_THE_WORLD : super.getTransform(context);
            }
        };
        return new Joined(List.of(head), transforms, null);
    }

    private static int level(Map<String, Integer> fitted, String chip) {
        int most = switch (chip) {
            case "silk_touch", "auto_smelt", "harvest", "magnet" -> 1;
            default -> 5;
        };
        return Math.clamp(fitted.getOrDefault(chip, 0), 0, most);
    }

    /** The parts drawn together, with the first one's look. */
    private static final class Joined implements BakedModel {
        private final List<BakedModel> parts;
        private final ItemTransforms transforms;
        final Joined flat;

        Joined(List<BakedModel> parts, ItemTransforms transforms, @Nullable Joined flat) {
            this.parts = parts;
            this.transforms = transforms;
            this.flat = flat;
        }

        /**
         * Forge and NeoForge ask the model for its transform and draw what comes back. Declared without @Override: the method
         * does not exist on Fabric.
         */
        // core-bypass: the loaders' per-context baked model hook; Core has no model hook
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
            BakedModel drawn = forContext(this, context);
            drawn.getTransforms().getTransform(context).apply(leftHand, pose);
            return drawn;
        }

        @Override
        public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random) {
            List<BakedQuad> quads = new ArrayList<>();
            for (BakedModel part : parts) {
                quads.addAll(part.getQuads(state, side, random));
            }
            return quads;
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
            return transforms;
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
