package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.core.UvMath;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.List;

/**
 * Slices full-block BakedQuads into lower or upper half slab quads with accurate UV mapping.
 */
public final class SlabQuadSlicer {
    private static final int VERTEX_STRIDE = 8;

    private SlabQuadSlicer() {}

    public static List<BakedQuad> sliceQuads(List<BakedQuad> source, UvMath.Half half, int tintOffset) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        List<BakedQuad> out = new ArrayList<>(source.size());
        for (BakedQuad quad : source) {
            out.add(sliceQuad(quad, half, tintOffset));
        }
        return out;
    }

    public static BakedQuad sliceQuad(BakedQuad quad, UvMath.Half half, int tintOffset) {
        int[] verts = quad.getVertices().clone();
        Direction dir = quad.getDirection();
        TextureAtlasSprite sprite = quad.getSprite();

        for (int i = 0; i < 4; i++) {
            int base = i * VERTEX_STRIDE;
            float y = Float.intBitsToFloat(verts[base + 1]);
            float newY = UvMath.remapY(y, half);
            verts[base + 1] = Float.floatToRawIntBits(newY);

            if (dir != Direction.UP && dir != Direction.DOWN && sprite != null) {
                float v = Float.intBitsToFloat(verts[base + 5]);
                float newV = UvMath.remapSideV(sprite.getV0(), sprite.getV1(), v, half);
                verts[base + 5] = Float.floatToRawIntBits(newV);
            }
        }

        int tint = quad.getTintIndex();
        int newTint = (tint >= 0 && tintOffset > 0) ? (tint + tintOffset) : tint;
        return new BakedQuad(verts, newTint, dir, sprite, quad.isShade());
    }
}
