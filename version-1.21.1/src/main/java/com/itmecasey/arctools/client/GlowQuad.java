package com.itmecasey.arctools.client;

import net.minecraft.client.renderer.block.model.BakedQuad;

/**
 * A quad of a glowing part. The light is also baked into its vertices, which is all NeoForge and Forge need; Fabric's item
 * renderer ignores baked light, so a mixin there asks the quad.
 */
public final class GlowQuad extends BakedQuad {
    private final int light;

    GlowQuad(BakedQuad quad, int[] vertices, int emission) {
        super(vertices, quad.getTintIndex(), quad.getDirection(), quad.getSprite(), quad.isShade());
        this.light = emission << 4;
    }

    /** The light map value to draw with, given the light where the item is. */
    public int lit(int packed) {
        int block = Math.max(packed & 0xFFFF, light);
        int sky = Math.max(packed >>> 16 & 0xFFFF, light);
        return block | sky << 16;
    }
}
