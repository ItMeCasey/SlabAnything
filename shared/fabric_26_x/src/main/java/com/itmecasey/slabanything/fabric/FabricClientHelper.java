package com.itmecasey.slabanything.fabric;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.core.UvMath;
import com.itmecasey.slabanything.mixin.ItemModelsAccessor;
import com.itmecasey.slabanything.version.SlabColorHelper;
import com.itmecasey.slabanything.version.SlabItemModel;
import com.itmecasey.slabanything.version.SlabQuadSlicer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public final class FabricClientHelper {
    private static final Direction[] DIRS_AND_NULL = {
        Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null
    };

    private FabricClientHelper() {}

    public static void initClient() {
        ItemModelsAccessor.slabanything$getIdMapper().put(
            Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"),
            SlabItemModel.Unbaked.CODEC
        );

        ClientLifecycleEvents.CLIENT_STARTED.register(client ->
            client.getBlockColors().register(SlabColorHelper.createTintSources(), ModObjects.SLAB_BLOCK.get())
        );

        ModelLoadingPlugin.register(pluginContext ->
            pluginContext.modifyBlockModelAfterBake().register((model, context) -> {
                if (context.state().is(ModObjects.SLAB_BLOCK.get())) {
                    return new SlabBlockStateModel(model);
                }
                return model;
            })
        );
    }

    private static final class SlabBlockStateModel implements BlockStateModel, FabricBlockStateModel {
        private final BlockStateModel fallback;

        SlabBlockStateModel(BlockStateModel fallback) {
            this.fallback = fallback;
        }

        @Override
        public void collectParts(RandomSource rand, List<BlockStateModelPart> parts) {
            fallback.collectParts(rand, parts);
        }

        @Override
        public Material.Baked particleMaterial() {
            return fallback.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return fallback.materialFlags();
        }

        @Override
        public void emitQuads(QuadEmitter emitter, BlockAndTintGetter blockView, BlockPos pos,
                              BlockState state, RandomSource rand, Predicate<Direction> cullTest) {
            if (!(blockView.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe)) {
                fallback.emitQuads(emitter, blockView, pos, state, rand, cullTest);
                return;
            }
            SlabType type = state.hasProperty(SlabAnythingBlock.TYPE) ? state.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                emitHalf(slabBe.getBottomState(), UvMath.Half.BOTTOM, 0, rand, cullTest, emitter);
            }
            if (type == SlabType.TOP || type == SlabType.DOUBLE) {
                int tintOffset = (type == SlabType.DOUBLE) ? SlabColorHelper.TOP_TINT_INDEX : 0;
                emitHalf(slabBe.getTopState(), UvMath.Half.TOP, tintOffset, rand, cullTest, emitter);
            }
        }

        private static void emitHalf(BlockState sourceState, UvMath.Half half, int tintOffset,
                                     RandomSource rand, Predicate<Direction> cullTest, QuadEmitter emitter) {
            BlockStateModel sourceModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(sourceState);
            List<BlockStateModelPart> parts = new ArrayList<>();
            sourceModel.collectParts(rand, parts);

            for (BlockStateModelPart part : parts) {
                for (Direction dir : DIRS_AND_NULL) {
                    if (dir != null && cullTest.test(dir)) {
                        continue;
                    }
                    for (BakedQuad quad : part.getQuads(dir)) {
                        BakedQuad sliced = SlabQuadSlicer.sliceQuad(quad, half, tintOffset);
                        emitter.fromBakedQuad(sliced);
                        if (dir != null) {
                            emitter.cullFace(dir);
                        }
                        emitter.emit();
                    }
                }
            }
        }
    }
}
