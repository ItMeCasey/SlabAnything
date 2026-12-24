package com.itmecasey.slabanything.neoforge;

import net.minecraft.client.resources.model.geometry.BakedQuad;

/** NeoForge's quad material, which this Minecraft version builds its own way. */
final class NeoForgeQuads {
    private NeoForgeQuads() {
    }

    static BakedQuad.MaterialInfo tinted(BakedQuad.MaterialInfo mat, int index) {
        return new BakedQuad.MaterialInfo(
                mat.sprite(), mat.layer(),
                mat.itemRenderType(), mat.itemGlintRenderType(), mat.itemGlintSpecialRenderType(),
                index, mat.shadeDirectionOverride(), mat.lightEmission(), mat.ambientOcclusion());
    }
}
