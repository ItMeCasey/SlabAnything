package com.itmecasey.slabanything.fabric;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SmwtiCompat;
import com.itmecasey.slabanything.core.UvMath;
import com.itmecasey.slabanything.version.SlabColorHelper;
import com.itmecasey.slabanything.version.SlabItemModel;
import com.itmecasey.slabanything.version.SlabQuadSlicer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.client.renderer.v1.model.FabricBlockStateModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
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
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            SmwtiCompat.initClient();
            Block[] allSlabs = ModObjects.SLAB_BLOCKS.values().toArray(new Block[0]);
            if (allSlabs.length > 0) {
                client.getBlockColors().register(SlabColorHelper.createTintSources(), allSlabs);
            }
        });

        ModelLoadingPlugin.register(pluginContext -> {
            // the slabs have no blockstate files, and Fabric's after-bake event skips a state that has no model
            for (SlabAnythingBlock slab : ModObjects.SLAB_BLOCKS.values()) {
                SlabRoot root = new SlabRoot(new SlabBlockStateModel(slab.getSourceBlock()));
                pluginContext.registerBlockStateResolver(slab, context ->
                    context.block().getStateDefinition().getPossibleStates().forEach(state -> context.setModel(state, root)));
            }
            pluginContext.modifyItemModelAfterBake().register((model, context) -> {
                Item item = BuiltInRegistries.ITEM.getValue(context.itemId());
                if (item instanceof SlabAnythingItem slabItem) {
                    return new SlabItemModel(slabItem.getSourceBlock());
                }
                return model;
            });
        });
    }

    private record SlabRoot(BlockStateModel model) implements BlockStateModel.UnbakedRoot {
        @Override
        public BlockStateModel bake(BlockState state, ModelBaker baker) {
            return model;
        }

        @Override
        public Object visualEqualityGroup(BlockState state) {
            return state;
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {}
    }

    private static final class SlabBlockStateModel implements BlockStateModel, FabricBlockStateModel {
        private final Block sourceBlock;

        SlabBlockStateModel(Block sourceBlock) {
            this.sourceBlock = sourceBlock;
        }

        private BlockStateModel source() {
            return Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(sourceBlock.defaultBlockState());
        }

        @Override
        public void collectParts(RandomSource rand, List<BlockStateModelPart> parts) {
            source().collectParts(rand, parts);
        }

        @Override
        public Material.Baked particleMaterial() {
            return source().particleMaterial();
        }

        @Override
        public int materialFlags() {
            return source().materialFlags();
        }

        @Override
        public void emitQuads(QuadEmitter emitter, BlockAndTintGetter blockView, BlockPos pos,
                              BlockState state, RandomSource rand, Predicate<Direction> cullTest) {
            SlabType type = state.hasProperty(SlabAnythingBlock.TYPE) ? state.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            BlockState bottomState = sourceBlock.defaultBlockState();
            BlockState topState = bottomState;

            if (blockView.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
                if (!slabBe.getBottomBlockId().isEmpty()) bottomState = slabBe.getBottomState();
                if (!slabBe.getTopBlockId().isEmpty()) topState = slabBe.getTopState();
            }

            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                emitHalf(bottomState, UvMath.Half.BOTTOM, 0, rand, cullTest, emitter);
            }
            if (type == SlabType.TOP || type == SlabType.DOUBLE) {
                int tintOffset = (type == SlabType.DOUBLE) ? SlabColorHelper.TOP_TINT_INDEX : 0;
                emitHalf(topState, UvMath.Half.TOP, tintOffset, rand, cullTest, emitter);
            }
        }

        private static void emitHalf(BlockState sourceState, UvMath.Half half, int tintOffset,
                                     RandomSource rand, Predicate<Direction> cullTest, QuadEmitter emitter) {
            BlockStateModel sourceModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(sourceState);
            boolean solid = SlabQuadSlicer.drawnSolid(sourceState);
            List<BlockStateModelPart> parts = new ArrayList<>();
            sourceModel.collectParts(rand, parts);

            for (BlockStateModelPart part : parts) {
                for (Direction dir : DIRS_AND_NULL) {
                    if (dir != null && cullTest.test(dir)) {
                        continue;
                    }
                    for (BakedQuad quad : part.getQuads(dir)) {
                        BakedQuad sliced = SlabQuadSlicer.sliceQuad(quad, half, tintOffset, solid);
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
