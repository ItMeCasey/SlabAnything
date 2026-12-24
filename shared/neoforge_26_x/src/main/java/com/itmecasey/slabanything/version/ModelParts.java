package com.itmecasey.slabanything.version;

import java.util.List;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Asks another block's model for its parts, away from any level, the way this loader wants it. */
public final class ModelParts {
    private ModelParts() {
    }

    public static void collect(BlockStateModel model, BlockState state, RandomSource rand, List<BlockStateModelPart> parts) {
        model.collectParts(BlockAndTintGetter.EMPTY, BlockPos.ZERO, state, rand, parts);
    }

    public static Material.Baked particle(BlockStateModel model, BlockState state) {
        return model.particleMaterial(BlockAndTintGetter.EMPTY, BlockPos.ZERO, state);
    }

    public static int flags(BlockStateModel model, BlockState state) {
        return model.materialFlags(BlockAndTintGetter.EMPTY, BlockPos.ZERO, state);
    }
}
