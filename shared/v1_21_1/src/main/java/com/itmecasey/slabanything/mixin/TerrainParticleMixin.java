package com.itmecasey.slabanything.mixin;

import com.itmecasey.slabanything.common.SlabAnythingBlock;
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

/** A grass block's particles are plain dirt: Minecraft leaves out their green for that block only, so its slab needs the same. */
@Mixin(TerrainParticle.class)
public abstract class TerrainParticleMixin extends TextureSheetParticle {
    private TerrainParticleMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Inject(method = "<init>(Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDDLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V",
        at = @At("RETURN"))
    private void slabanything$plainDirt(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
                                        BlockState state, BlockPos pos, CallbackInfo ci) {
        if (state.getBlock() instanceof SlabAnythingBlock slab && slab.getSourceBlock() == Blocks.GRASS_BLOCK) {
            this.setColor(0.6F, 0.6F, 0.6F);
        }
    }
}
