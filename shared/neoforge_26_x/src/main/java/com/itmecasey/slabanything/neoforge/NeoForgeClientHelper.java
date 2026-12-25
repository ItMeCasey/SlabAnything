package com.itmecasey.slabanything.neoforge;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SmwtiCompat;
import com.itmecasey.slabanything.core.UvMath;
import com.itmecasey.slabanything.version.ModelParts;
import com.itmecasey.slabanything.version.SlabAwareBlockView;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class NeoForgeClientHelper {
    private NeoForgeClientHelper() {}

    public static void initClient(IEventBus modBus) {
        SlabQuadSlicer.tint = NeoForgeQuads::tinted;
        modBus.addListener(NeoForgeClientHelper::onClientSetup);
        modBus.addListener(NeoForgeClientHelper::onTintSources);
        modBus.addListener(NeoForgeClientHelper::onModifyBakingResult);
        if ("1".equals(System.getenv("SLABANYTHING_SHOWCASE"))) {
            SlabShowcase.install();
        }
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
            SmwtiCompat.initClient();
        });
    }

    private static void onTintSources(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(SlabColorHelper.createTintSources(), ModObjects.SLAB_BLOCKS.values().toArray(new Block[0]));
    }

    private static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        Map<BlockState, BlockStateModel> blockModels = event.getBakingResult().blockStateModels();
        BlockStateModel missing = event.getBakingResult().missingModels().block();
        for (SlabAnythingBlock slabBlock : ModObjects.SLAB_BLOCKS.values()) {
            for (BlockState bs : slabBlock.getStateDefinition().getPossibleStates()) {
                blockModels.put(bs, new SlabBlockStateModel(slabBlock.getSourceBlock(), bs, missing));
            }
        }
        var itemModels = event.getBakingResult().itemStackModels();
        for (Map.Entry<Block, SlabAnythingItem> entry : ModObjects.SLAB_ITEMS.entrySet()) {
            Identifier itemId = BuiltInRegistries.ITEM.getKey(entry.getValue());
            itemModels.put(itemId, new SlabItemModel(entry.getKey()));
        }
    }

    private static final class SlabBlockStateModel implements DynamicBlockStateModel {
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

        // the game still requires this method
        @SuppressWarnings("deprecation")
        @Override
        public void collectParts(RandomSource rand, List<BlockStateModelPart> parts) {
            SlabType type = selfState.hasProperty(SlabAnythingBlock.TYPE) ? selfState.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            BlockState s = sourceBlock.defaultBlockState();
            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                addHalfParts(null, null, s, UvMath.Half.BOTTOM, 0, rand, parts);
            }
            if (type == SlabType.TOP || type == SlabType.DOUBLE) {
                addHalfParts(null, null, s, UvMath.Half.TOP, 0, rand, parts);
            }
        }

        @Override
        public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state,
                                 RandomSource rand, List<BlockStateModelPart> parts) {
            SlabType type = state.hasProperty(SlabAnythingBlock.TYPE) ? state.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            BlockState bottomState = sourceBlock.defaultBlockState();
            BlockState topState = bottomState;

            if (level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
                if (!slabBe.getBottomBlockId().isEmpty()) {
                    bottomState = slabBe.getBottomState();
                }
                if (!slabBe.getTopBlockId().isEmpty()) {
                    topState = slabBe.getTopState();
                }
            }

            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                addHalfParts(level, pos, bottomState, UvMath.Half.BOTTOM, 0, rand, parts);
            }
            if (type == SlabType.TOP || type == SlabType.DOUBLE) {
                int tintOffset = (type == SlabType.DOUBLE) ? SlabColorHelper.TOP_TINT_INDEX : 0;
                addHalfParts(level, pos, topState, UvMath.Half.TOP, tintOffset, rand, parts);
            }
        }

        private static void addHalfParts(BlockAndTintGetter level, BlockPos pos, BlockState sourceState, UvMath.Half half, int tintOffset,
                                         RandomSource rand, List<BlockStateModelPart> out) {
            BlockStateModel sourceModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(sourceState);
            List<BlockStateModelPart> sourceParts = new ArrayList<>();
            if (level != null && pos != null) {
                sourceModel.collectParts(new SlabAwareBlockView(level, sourceState, half), pos, sourceState, rand, sourceParts);
            } else {
                ModelParts.collect(sourceModel, sourceState, rand, sourceParts);
            }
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

        @SuppressWarnings("deprecation") // Minecraft's own, which every part must have
        @Override
        public boolean useAmbientOcclusion() {
            return delegate.useAmbientOcclusion();
        }

        @Override
        public net.minecraft.util.TriState ambientOcclusion() {
            return delegate.ambientOcclusion();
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
