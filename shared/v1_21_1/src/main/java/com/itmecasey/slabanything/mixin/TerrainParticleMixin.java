package com.itmecasey.slabanything.mixin;

import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Colors a slab's particles like those of the block it is made of, which also gives them their texture. Minecraft leaves out the
 * green of a grass block's particles for that block only.
 */
@Mixin(TerrainParticle.class)
public abstract class TerrainParticleMixin extends TextureSheetParticle {
    private TerrainParticleMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Inject(method = "<init>(Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDDLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V",
        at = @At("RETURN"))
    private void slabanything$sourceColor(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
                                        BlockState state, BlockPos pos, CallbackInfo ci) {
        if (state.getBlock() instanceof SlabAnythingBlock slab) {
            BlockState source = slab.getSourceBlock().defaultBlockState();
            int tint = source.is(Blocks.GRASS_BLOCK) || !SlabEligibilityCache.getConfig().inheritBiomeTint
                ? -1 : Minecraft.getInstance().getBlockColors().getColor(source, level, pos, 0);
            this.setColor(0.6F * (tint >> 16 & 255) / 255, 0.6F * (tint >> 8 & 255) / 255, 0.6F * (tint & 255) / 255);
        }
    }
}
