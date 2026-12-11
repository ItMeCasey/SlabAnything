package com.itmecasey.slabanything.fabric;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.version.SlabColorHelper;
import com.itmecasey.slabanything.core.UvMath;
import com.itmecasey.slabanything.version.SlabQuadSlicer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.List;
import java.util.function.Supplier;

public final class FabricClientHelper {
    private static final Direction[] DIRS_AND_NULL = {
        Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null
    };

    private FabricClientHelper() {}

    public static void initClient() {
        ColorProviderRegistry.BLOCK.register(SlabColorHelper::getBlockColor, ModObjects.SLAB_BLOCK.get());
        ColorProviderRegistry.ITEM.register(SlabColorHelper::getItemColor, ModObjects.SLAB_ITEM.get());

        ModelLoadingPlugin.register(pluginContext ->
            pluginContext.modifyModelAfterBake().register((model, context) -> {
                ModelResourceLocation topId = context.topLevelId();
                if (topId != null && topId.id().getNamespace().equals(ModObjects.MOD_ID) && topId.id().getPath().equals("slab")) {
                    return new SlabBakedModel(model);
                }
                return model;
            })
        );
    }

    private static final class SlabBakedModel extends ForwardingBakedModel implements FabricBakedModel {
        SlabBakedModel(BakedModel wrapped) {
            this.wrapped = wrapped;
        }

        @Override
        public boolean isVanillaAdapter() {
            return false;
        }

        @Override
        public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos,
                                   Supplier<RandomSource> randomSupplier, RenderContext context) {
            if (!(blockView.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe)) {
                super.emitBlockQuads(blockView, state, pos, randomSupplier, context);
                return;
            }

            SlabType type = state.hasProperty(SlabAnythingBlock.TYPE) ? state.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            QuadEmitter emitter = context.getEmitter();

            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                emitHalf(slabBe.getBottomState(), UvMath.Half.BOTTOM, 0, randomSupplier, emitter);
            }
            if (type == SlabType.TOP || type == SlabType.DOUBLE) {
                int tintOffset = (type == SlabType.DOUBLE) ? SlabColorHelper.TOP_TINT_OFFSET : 0;
                emitHalf(slabBe.getTopState(), UvMath.Half.TOP, tintOffset, randomSupplier, emitter);
            }
        }

        @Override
        public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {
            BlockState sourceState = SlabAnythingItem.getSourceBlock(stack).defaultBlockState();
            emitHalf(sourceState, UvMath.Half.BOTTOM, 0, randomSupplier, context.getEmitter());
        }

        private static void emitHalf(BlockState sourceState, UvMath.Half half, int tintOffset,
                                     Supplier<RandomSource> randomSupplier, QuadEmitter emitter) {
            BakedModel sourceModel = Minecraft.getInstance().getBlockRenderer().getBlockModel(sourceState);
            Renderer renderer = RendererAccess.INSTANCE.getRenderer();
            var material = renderer != null ? renderer.materialFinder().find() : null;

            for (Direction dir : DIRS_AND_NULL) {
                List<BakedQuad> quads = sourceModel.getQuads(sourceState, dir, randomSupplier.get());
                for (BakedQuad quad : quads) {
                    BakedQuad sliced = SlabQuadSlicer.sliceQuad(quad, half, tintOffset);
                    emitter.fromVanilla(sliced, material, dir);
                    emitter.emit();
                }
            }
        }
    }
}
