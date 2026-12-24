package com.itmecasey.slabanything.version;

import java.util.List;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;

/** Asks another block's model for its parts, away from any level, the way this loader wants it. */
public final class ModelParts {
    private ModelParts() {
    }

    public static void collect(BlockStateModel model, BlockState state, RandomSource rand, List<BlockStateModelPart> parts) {
        model.collectParts(rand, parts, ModelData.EMPTY);
    }

    public static Material.Baked particle(BlockStateModel model, BlockState state) {
        return model.particleMaterial(ModelData.EMPTY);
    }

    public static int flags(BlockStateModel model, BlockState state) {
        return model.materialFlags();
    }
}
