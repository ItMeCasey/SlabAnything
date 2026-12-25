package com.itmecasey.slabanything.forge;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SmwtiCompat;
import com.itmecasey.slabanything.core.UvMath;
import com.itmecasey.slabanything.version.ModelParts;
import com.itmecasey.slabanything.version.SlabColorHelper;
import com.itmecasey.slabanything.version.SlabItemModel;
import com.itmecasey.slabanything.version.SlabQuadSlicer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ForgeClientHelper {
    private static final ModelProperty<BlockState> BOTTOM_PROP = new ModelProperty<>();
    private static final ModelProperty<BlockState> TOP_PROP = new ModelProperty<>();
    private static final ModelProperty<SlabType> TYPE_PROP = new ModelProperty<>();

    private ForgeClientHelper() {}

    public static void initClient(FMLJavaModLoadingContext context) {
        SmwtiCompat.initClient();
        RegisterColorHandlersEvent.Block.BUS.addListener(ForgeClientHelper::onBlockColors);
        ModelEvent.ModifyBakingResult.BUS.addListener(ForgeClientHelper::onModifyBakingResult);
    }

    private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        Block[] allSlabs = ModObjects.SLAB_BLOCKS.values().toArray(new Block[0]);
        if (allSlabs.length > 0) {
            event.register(SlabColorHelper.createTintSources(), allSlabs);
        }
    }

    private static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<BlockState, BlockStateModel> blockModels = event.getResults().blockStateModels();
        BlockStateModel missing = event.getResults().missingModels().block();
        for (SlabAnythingBlock slabBlock : ModObjects.SLAB_BLOCKS.values()) {
            for (BlockState bs : slabBlock.getStateDefinition().getPossibleStates()) {
                blockModels.put(bs, new SlabBlockStateModel(slabBlock.getSourceBlock(), bs, missing));
            }
        }
        var itemModels = event.getResults().itemStackModels();
        for (Map.Entry<Block, SlabAnythingItem> entry : ModObjects.SLAB_ITEMS.entrySet()) {
            Identifier itemId = BuiltInRegistries.ITEM.getKey(entry.getValue());
            itemModels.put(itemId, new SlabItemModel(entry.getKey()));
        }
    }

    private static final class SlabBlockStateModel implements BlockStateModel {
        private final Block sourceBlock;
        private final BlockState selfState;
        private final BlockStateModel fallback;

        SlabBlockStateModel(Block sourceBlock, BlockState selfState, BlockStateModel fallback) {
            this.sourceBlock = sourceBlock;
            this.selfState = selfState;
            this.fallback = fallback;
        }

        // the game still requires this method
        @SuppressWarnings("deprecation")
        @Override
        public void collectParts(RandomSource rand, List<BlockStateModelPart> parts) {
            addDefaultParts(rand, parts);
        }

        private void addDefaultParts(RandomSource rand, List<BlockStateModelPart> parts) {
            SlabType type = selfState.hasProperty(SlabAnythingBlock.TYPE) ? selfState.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            BlockState s = sourceBlock.defaultBlockState();
            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                addHalfParts(s, UvMath.Half.BOTTOM, 0, rand, parts);
            }
            if (type == SlabType.TOP || type == SlabType.DOUBLE) {
                addHalfParts(s, UvMath.Half.TOP, 0, rand, parts);
            }
        }

        // the game still requires this method
        @SuppressWarnings("deprecation")
        @Override
        public Material.Baked particleMaterial() {
            BlockState s = sourceBlock.defaultBlockState();
            BlockStateModel m = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(s);
            return ModelParts.particle(m != null ? m : fallback, s);
        }

        // the game still requires this method
        @SuppressWarnings("deprecation")
        @Override
        public int materialFlags() {
            BlockState s = sourceBlock.defaultBlockState();
            BlockStateModel m = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(s);
            return ModelParts.flags(m != null ? m : fallback, s);
        }

        @Override
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
            SlabType type = state.hasProperty(SlabAnythingBlock.TYPE) ? state.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            BlockState bottom = sourceBlock.defaultBlockState();
            BlockState top = bottom;
            if (level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
                if (!slabBe.getBottomBlockId().isEmpty()) bottom = slabBe.getBottomState();
                if (!slabBe.getTopBlockId().isEmpty()) top = slabBe.getTopState();
            }
            return ModelData.builder().with(BOTTOM_PROP, bottom).with(TOP_PROP, top).with(TYPE_PROP, type).build();
        }

        @Override
        public void collectParts(RandomSource rand, List<BlockStateModelPart> parts, ModelData data) {
            SlabType type = data.get(TYPE_PROP);
            if (type == null) {
                addDefaultParts(rand, parts);
                return;
            }
            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                BlockState bottom = data.get(BOTTOM_PROP);
                if (bottom != null) addHalfParts(bottom, UvMath.Half.BOTTOM, 0, rand, parts);
            }
            if (type == SlabType.TOP || type == SlabType.DOUBLE) {
                BlockState top = data.get(TOP_PROP);
                if (top != null) {
                    int tintOffset = (type == SlabType.DOUBLE) ? SlabColorHelper.TOP_TINT_INDEX : 0;
                    addHalfParts(top, UvMath.Half.TOP, tintOffset, rand, parts);
                }
            }
        }

        private static void addHalfParts(BlockState sourceState, UvMath.Half half, int tintOffset,
                                         RandomSource rand, List<BlockStateModelPart> out) {
            BlockStateModel sourceModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(sourceState);
            List<BlockStateModelPart> sourceParts = new ArrayList<>();
            ModelParts.collect(sourceModel, sourceState, rand, sourceParts);
            for (BlockStateModelPart part : sourceParts) {
                out.add(new SlicedPart(part, half, tintOffset, SlabQuadSlicer.drawnSolid(sourceState)));
            }
        }
    }

    private static final class SlicedPart implements BlockStateModelPart {
        private final BlockStateModelPart delegate;
        private final UvMath.Half half;
        private final int tintOffset;
        private final boolean solid;

        SlicedPart(BlockStateModelPart delegate, UvMath.Half half, int tintOffset, boolean solid) {
            this.delegate = delegate;
            this.half = half;
            this.tintOffset = tintOffset;
            this.solid = solid;
        }

        @Override
        public List<BakedQuad> getQuads(Direction dir) {
            return SlabQuadSlicer.sliceQuads(delegate.getQuads(dir), half, tintOffset, solid);
        }

        @Override
        public boolean useAmbientOcclusion() {
            return delegate.useAmbientOcclusion();
        }

        @Override
        public Material.Baked particleMaterial() {
            return delegate.particleMaterial();
        }

        @Override
        public int materialFlags() {
            return delegate.materialFlags();
        }
    }
}
