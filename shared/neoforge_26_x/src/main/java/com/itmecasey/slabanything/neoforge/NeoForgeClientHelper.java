package com.itmecasey.slabanything.neoforge;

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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class NeoForgeClientHelper {
    private NeoForgeClientHelper() {}

    public static void initClient(IEventBus modBus) {
        modBus.addListener(NeoForgeClientHelper::onClientSetup);
        modBus.addListener(NeoForgeClientHelper::onModifyBakingResult);
        if ("true".equals(System.getProperty("slabanything.smokeExit"))) {
            var ticks = new java.util.concurrent.atomic.AtomicInteger();
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post tick) -> {
                if (ticks.incrementAndGet() >= 20) {
                    Minecraft.getInstance().stop();
                }
            });
        }
    }

    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemModelsAccessor.slabanything$getIdMapper().put(
                Identifier.fromNamespaceAndPath(ModObjects.MOD_ID, "slab"),
                SlabItemModel.Unbaked.CODEC
            );
            Minecraft.getInstance().getBlockColors().register(
                SlabColorHelper.createTintSources(),
                ModObjects.SLAB_BLOCK.get()
            );
        });
    }

    private static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<BlockState, BlockStateModel> models = event.getBakingResult().blockStateModels();
        for (Map.Entry<BlockState, BlockStateModel> entry : models.entrySet()) {
            if (entry.getKey().is(ModObjects.SLAB_BLOCK.get())) {
                entry.setValue(new SlabBlockStateModel(entry.getValue()));
            }
        }
    }

    private static final class SlabBlockStateModel implements DynamicBlockStateModel {
        private final BlockStateModel fallback;

        SlabBlockStateModel(BlockStateModel fallback) {
            this.fallback = fallback;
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
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state,
                                 RandomSource rand, List<BlockStateModelPart> parts) {
            if (!(level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe)) {
                fallback.collectParts(rand, parts);
                return;
            }
            SlabType type = state.hasProperty(SlabAnythingBlock.TYPE) ? state.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                addHalfParts(slabBe.getBottomState(), UvMath.Half.BOTTOM, 0, rand, parts);
            }
            if (type == SlabType.TOP || type == SlabType.DOUBLE) {
                int tintOffset = (type == SlabType.DOUBLE) ? SlabColorHelper.TOP_TINT_INDEX : 0;
                addHalfParts(slabBe.getTopState(), UvMath.Half.TOP, tintOffset, rand, parts);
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
