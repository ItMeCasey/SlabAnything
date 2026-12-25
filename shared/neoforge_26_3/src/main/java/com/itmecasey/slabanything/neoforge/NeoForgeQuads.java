package com.itmecasey.slabanything.neoforge;

import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.resources.model.geometry.BakedQuad;

/** NeoForge's quad material, which this Minecraft version builds its own way. */
final class NeoForgeQuads {
    private NeoForgeQuads() {
    }

    static BakedQuad.MaterialInfo tinted(BakedQuad.MaterialInfo mat, ChunkSectionLayer layer, int index) {
        return new BakedQuad.MaterialInfo(
                mat.sprite(), layer,
                mat.itemRenderType(), mat.itemGlintRenderType(), mat.itemGlintSpecialRenderType(),
                index, mat.shadeDirectionOverride(), mat.lightEmission(), mat.ambientOcclusion());
    }
}
