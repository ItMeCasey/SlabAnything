package com.itmecasey.slabanything.fabric;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SmwtiCompat;
import com.itmecasey.slabanything.core.UvMath;
import com.itmecasey.slabanything.version.SlabColorHelper;
import com.itmecasey.slabanything.version.SlabQuadSlicer;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.FabricBakedModel;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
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
        SmwtiCompat.initClient();
        Block[] allSlabs = ModObjects.SLAB_BLOCKS.values().toArray(new Block[0]);
        if (allSlabs.length > 0) {
            ColorProviderRegistry.BLOCK.register(SlabColorHelper::getBlockColor, allSlabs);
        }
        Item[] allItems = ModObjects.SLAB_ITEMS.values().toArray(new Item[0]);
        if (allItems.length > 0) {
            ColorProviderRegistry.ITEM.register(SlabColorHelper::getItemColor, allItems);
        }

        ModelLoadingPlugin.register(pluginContext ->
            pluginContext.modifyModelAfterBake().register((model, context) -> {
                ModelResourceLocation topId = context.topLevelId();
                if (topId != null && ModObjects.REGISTERED_SLAB_IDS.contains(topId.id().toString())) {
                    return new SlabBakedModel(model, topId.id());
                }
                return model;
            })
        );
    }

    private static final class SlabBakedModel extends ForwardingBakedModel implements FabricBakedModel {
        private final ResourceLocation slabId;

        SlabBakedModel(BakedModel wrapped, ResourceLocation slabId) {
            this.wrapped = wrapped;
            this.slabId = slabId;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return BuiltInRegistries.BLOCK.get(slabId) instanceof SlabAnythingBlock slab
                ? Minecraft.getInstance().getBlockRenderer().getBlockModel(slab.getSourceBlock().defaultBlockState()).getParticleIcon()
                : super.getParticleIcon();
        }

        @Override
        public boolean isVanillaAdapter() {
            return false;
        }

        @Override
        public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos,
                                   Supplier<RandomSource> randomSupplier, RenderContext context) {
            if (!(state.getBlock() instanceof SlabAnythingBlock slabBlock)) {
                super.emitBlockQuads(blockView, state, pos, randomSupplier, context);
                return;
            }

            SlabType type = state.hasProperty(SlabAnythingBlock.TYPE) ? state.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            BlockState bottomState = slabBlock.getSourceBlock().defaultBlockState();
            BlockState topState = bottomState;

            if (blockView.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
                if (!slabBe.getBottomBlockId().isEmpty()) bottomState = slabBe.getBottomState();
                if (!slabBe.getTopBlockId().isEmpty()) topState = slabBe.getTopState();
            }

            QuadEmitter emitter = context.getEmitter();
            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                emitHalf(bottomState, UvMath.Half.BOTTOM, 0, randomSupplier, emitter);
            }
            if (type == SlabType.TOP || type == SlabType.DOUBLE) {
                int tintOffset = (type == SlabType.DOUBLE) ? SlabColorHelper.TOP_TINT_OFFSET : 0;
                emitHalf(topState, UvMath.Half.TOP, tintOffset, randomSupplier, emitter);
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
            // the slab block itself is drawn as solid, so each half says how its source block is drawn
            var material = renderer != null
                ? renderer.materialFinder().blendMode(BlendMode.fromRenderLayer(ItemBlockRenderTypes.getChunkRenderType(sourceState))).find()
                : null;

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
