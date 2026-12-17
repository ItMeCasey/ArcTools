package com.itmecasey.arctools.client;

import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

/**
 * A quad drawn at full brightness. The brightness is baked into its vertices, which Forge reads by itself; on Fabric a mixin
 * looks for this class where items are drawn.
 */
public final class EmissiveQuad extends BakedQuad {
    public EmissiveQuad(int[] vertices, Direction face, TextureAtlasSprite sprite) {
        super(vertices, -1, face, sprite, false);
    }
}
