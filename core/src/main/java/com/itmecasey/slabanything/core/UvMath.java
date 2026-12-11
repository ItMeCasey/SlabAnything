package com.itmecasey.slabanything.core;

/**
 * Pure-Java math helpers for slicing full-block quad positions and texture UVs
 * into lower-half (bottom) or upper-half (top) slab geometry.
 */
public final class UvMath {

    public enum Half {
        BOTTOM,
        TOP
    }

    private UvMath() {}

    /**
     * Remaps a vertex Y coordinate in [0, 1] into the target slab half:
     * BOTTOM -> [0.0, 0.5], TOP -> [0.5, 1.0].
     */
    public static float remapY(float y, Half half) {
        float clamped = Math.max(0.0f, Math.min(1.0f, y));
        return half == Half.BOTTOM ? clamped * 0.5f : 0.5f + clamped * 0.5f;
    }

    /**
     * Remaps a side-face texture V coordinate from a full-block sprite [v0, v1]
     * (where v0 is the top of the sprite at y=1 and v1 is the bottom at y=0)
     * to match the vertex's new Y position in the slab half.
     *
     * @param v0     top V of the sprite (corresponding to y = 1.0)
     * @param v1     bottom V of the sprite (corresponding to y = 0.0)
     * @param origV  original vertex V coordinate
     * @param half   target slab half
     * @return sliced V coordinate
     */
    public static float remapSideV(float v0, float v1, float origV, Half half) {
        float span = v1 - v0;
        if (Math.abs(span) < 1e-7f) {
            return origV;
        }
        // t in [0, 1] where 0 = top of sprite (v0, y=1), 1 = bottom of sprite (v1, y=0)
        float t = (origV - v0) / span;
        float clampedT = Math.max(0.0f, Math.min(1.0f, t));
        // BOTTOM half uses bottom half of sprite: t in [0.5, 1.0]
        // TOP half uses top half of sprite: t in [0.0, 0.5]
        float newT = (half == Half.BOTTOM) ? (0.5f + clampedT * 0.5f) : (clampedT * 0.5f);
        return v0 + newT * span;
    }
}
