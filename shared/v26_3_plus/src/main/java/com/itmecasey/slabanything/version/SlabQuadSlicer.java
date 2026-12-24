package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.core.UvMath;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

/**
 * Slices 26.x record-based BakedQuads into lower or upper half slab quads with accurate UV mapping.
 */
public final class SlabQuadSlicer {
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

    /** A quad's material with another tint index. */
    public interface Tint {
        BakedQuad.MaterialInfo apply(BakedQuad.MaterialInfo mat, int index);
    }

    /** NeoForge puts its own here: its quads also carry whether they use ambient occlusion. */
    public static Tint tint = SlabQuadSlicer::tinted;

    @SuppressWarnings("deprecation") // deprecated on NeoForge only, which has its own above
    private static BakedQuad.MaterialInfo tinted(BakedQuad.MaterialInfo mat, int index) {
        return new BakedQuad.MaterialInfo(
                mat.sprite(), mat.layer(),
                mat.itemRenderType(), mat.itemGlintRenderType(), mat.itemGlintSpecialRenderType(),
                index, mat.shadeDirectionOverride(), mat.lightEmission());
    }

    public static BakedQuad sliceQuad(BakedQuad quad, UvMath.Half half, int tintOffset) {
        Vector3fc p0 = remapPos(quad.position0(), half);
        Vector3fc p1 = remapPos(quad.position1(), half);
        Vector3fc p2 = remapPos(quad.position2(), half);
        Vector3fc p3 = remapPos(quad.position3(), half);

        Direction dir = quad.direction();
        BakedQuad.MaterialInfo mat = quad.materialInfo();
        TextureAtlasSprite sprite = mat.sprite();

        long uv0 = remapUv(quad.packedUV0(), dir, sprite, half);
        long uv1 = remapUv(quad.packedUV1(), dir, sprite, half);
        long uv2 = remapUv(quad.packedUV2(), dir, sprite, half);
        long uv3 = remapUv(quad.packedUV3(), dir, sprite, half);

        if (tintOffset > 0 && mat.tintIndex() >= 0) {
            mat = tint.apply(mat, mat.tintIndex() + tintOffset);
        }

        return new BakedQuad(p0, p1, p2, p3, uv0, uv1, uv2, uv3, dir, mat);
    }

    private static Vector3fc remapPos(Vector3fc p, UvMath.Half half) {
        return new Vector3f(p.x(), UvMath.remapY(p.y(), half), p.z());
    }

    private static long remapUv(long packedUv, Direction dir, TextureAtlasSprite sprite, UvMath.Half half) {
        if (dir == Direction.UP || dir == Direction.DOWN || sprite == null) {
            return packedUv;
        }
        float u = UVPair.unpackU(packedUv);
        float v = UVPair.unpackV(packedUv);
        float newV = UvMath.remapSideV(sprite.getV0(), sprite.getV1(), v, half);
        return UVPair.pack(u, newV);
    }
}
