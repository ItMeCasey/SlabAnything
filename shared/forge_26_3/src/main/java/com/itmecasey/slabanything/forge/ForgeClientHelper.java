package com.itmecasey.slabanything.forge;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.core.UvMath;
import com.itmecasey.slabanything.mixin.ItemModelsAccessor;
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
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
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
        FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(ForgeClientHelper::onClientSetup);
        RegisterColorHandlersEvent.Block.BUS.addListener(ForgeClientHelper::onBlockColors);
        ModelEvent.ModifyBakingResult.BUS.addListener(ForgeClientHelper::onModifyBakingResult);
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() ->
            ItemModelsAccessor.slabanything$getIdMapper().put(
                Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"),
                SlabItemModel.Unbaked.CODEC
            )
        );
    }

    private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register(SlabColorHelper.createTintSources(), ModObjects.SLAB_BLOCK.get());
    }

    private static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<BlockState, BlockStateModel> models = event.getResults().blockStateModels();
        for (Map.Entry<BlockState, BlockStateModel> entry : models.entrySet()) {
            if (entry.getKey().is(ModObjects.SLAB_BLOCK.get())) {
                entry.setValue(new SlabBlockStateModel(entry.getValue()));
            }
        }
    }

    private static final class SlabBlockStateModel implements BlockStateModel {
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
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
            if (level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
                SlabType type = state.hasProperty(SlabAnythingBlock.TYPE) ? state.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
                return ModelData.builder()
                    .with(BOTTOM_PROP, slabBe.getBottomState())
                    .with(TOP_PROP, slabBe.getTopState())
                    .with(TYPE_PROP, type)
                    .build();
            }
            return modelData;
        }

        @Override
        public void collectParts(RandomSource rand, List<BlockStateModelPart> parts, ModelData data) {
            SlabType type = data.get(TYPE_PROP);
            if (type == null) {
                fallback.collectParts(rand, parts);
                return;
            }
            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                BlockState bottom = data.get(BOTTOM_PROP);
                if (bottom != null) {
                    addHalfParts(bottom, UvMath.Half.BOTTOM, 0, rand, parts);
                }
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
            sourceModel.collectParts(rand, sourceParts);
            for (BlockStateModelPart part : sourceParts) {
                out.add(new SlicedPart(part, half, tintOffset));
            }
        }
    }

    private static final class SlicedPart implements BlockStateModelPart {
        private final BlockStateModelPart delegate;
        private final UvMath.Half half;
        private final int tintOffset;

        SlicedPart(BlockStateModelPart delegate, UvMath.Half half, int tintOffset) {
            this.delegate = delegate;
            this.half = half;
            this.tintOffset = tintOffset;
        }

        @Override
        public List<BakedQuad> getQuads(Direction dir) {
            return SlabQuadSlicer.sliceQuads(delegate.getQuads(dir), half, tintOffset);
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
