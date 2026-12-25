package com.itmecasey.slabanything.forge;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SmwtiCompat;
import com.itmecasey.slabanything.core.UvMath;
import com.itmecasey.slabanything.version.SlabColorHelper;
import com.itmecasey.slabanything.version.SlabQuadSlicer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraftforge.client.ChunkRenderTypeSet;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.client.model.data.ModelData;
import net.minecraftforge.client.model.data.ModelProperty;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

import java.util.ArrayList;
import java.util.List;

public final class ForgeClientHelper {
    private static final ModelProperty<BlockState> BOTTOM_PROP = new ModelProperty<>();
    private static final ModelProperty<BlockState> TOP_PROP = new ModelProperty<>();

    private ForgeClientHelper() {}

    public static void initClient(FMLJavaModLoadingContext context) {
        SmwtiCompat.initClient();
        IEventBus modBus = context.getModEventBus();
        modBus.addListener(ForgeClientHelper::onBlockColors);
        modBus.addListener(ForgeClientHelper::onItemColors);
        modBus.addListener(ForgeClientHelper::onModifyBakingResult);
    }

    private static void onBlockColors(RegisterColorHandlersEvent.Block event) {
        Block[] allSlabs = ModObjects.SLAB_BLOCKS.values().toArray(new Block[0]);
        if (allSlabs.length > 0) {
            event.register(SlabColorHelper::getBlockColor, allSlabs);
        }
    }

    private static void onItemColors(RegisterColorHandlersEvent.Item event) {
        Item[] allItems = ModObjects.SLAB_ITEMS.values().toArray(new Item[0]);
        if (allItems.length > 0) {
            event.register(SlabColorHelper::getItemColor, allItems);
        }
    }

    private static void onModifyBakingResult(ModelEvent.ModifyBakingResult event) {
        for (ModelResourceLocation mrl : new ArrayList<>(event.getModels().keySet())) {
            ResourceLocation id = mrl.id();
            if (ModObjects.REGISTERED_SLAB_IDS.contains(id.toString())) {
                BakedModel original = event.getModels().get(mrl);
                event.getModels().put(mrl, new SlabBakedModel(original, id));
            }
        }
    }

    private static final class SlabBakedModel extends BakedModelWrapper<BakedModel> {
        private final ItemOverrides overrides = new ItemOverrides() {
            @Override
            public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
                BlockState sourceState = SlabAnythingItem.getSourceBlock(stack).defaultBlockState();
                return new SlabItemBakedModel(originalModel, sourceState);
            }
        };

        private final ResourceLocation slabId;

        SlabBakedModel(BakedModel original, ResourceLocation slabId) {
            super(original);
            this.slabId = slabId;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return getParticleIcon(ModelData.EMPTY);
        }

        @Override
        public TextureAtlasSprite getParticleIcon(ModelData data) {
            BlockState source = data.get(BOTTOM_PROP);
            if (source == null) {
                if (!(BuiltInRegistries.BLOCK.get(slabId) instanceof SlabAnythingBlock slab)) {
                    return super.getParticleIcon(data);
                }
                source = slab.getSourceBlock().defaultBlockState();
            }
            return Minecraft.getInstance().getBlockRenderer().getBlockModel(source).getParticleIcon(ModelData.EMPTY);
        }

        @Override
        public ItemOverrides getOverrides() {
            return overrides;
        }

        @Override
        public ModelData getModelData(BlockAndTintGetter level, BlockPos pos, BlockState state, ModelData modelData) {
            if (!(state.getBlock() instanceof SlabAnythingBlock slabBlock)) {
                return modelData;
            }
            BlockState bottom = slabBlock.getSourceBlock().defaultBlockState();
            BlockState top = bottom;
            if (level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
                if (!slabBe.getBottomBlockId().isEmpty()) bottom = slabBe.getBottomState();
                if (!slabBe.getTopBlockId().isEmpty()) top = slabBe.getTopState();
            }
            return ModelData.builder().with(BOTTOM_PROP, bottom).with(TOP_PROP, top).build();
        }

        @Override
        public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
            return ChunkRenderTypeSet.of(RenderType.translucent());
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType renderType) {
            if (state == null || !(state.getBlock() instanceof SlabAnythingBlock slabBlock)) {
                return super.getQuads(state, side, rand, data, renderType);
            }
            SlabType type = state.getValue(SlabAnythingBlock.TYPE);
            List<BakedQuad> out = new ArrayList<>();
            // every slab is drawn in the translucent layer, so the source gives its quads of all layers

            BlockState bottom = data.get(BOTTOM_PROP);
            if (bottom == null) bottom = slabBlock.getSourceBlock().defaultBlockState();
            BlockState top = data.get(TOP_PROP);
            if (top == null) top = slabBlock.getSourceBlock().defaultBlockState();

            if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
                BakedModel m = Minecraft.getInstance().getBlockRenderer().getBlockModel(bottom);
                out.addAll(SlabQuadSlicer.sliceQuads(m.getQuads(bottom, side, rand, ModelData.EMPTY, null), UvMath.Half.BOTTOM, 0));
            }
            if (type == SlabType.TOP || type == SlabType.DOUBLE) {
                BakedModel m = Minecraft.getInstance().getBlockRenderer().getBlockModel(top);
                int tintOffset = (type == SlabType.DOUBLE) ? SlabColorHelper.TOP_TINT_OFFSET : 0;
                out.addAll(SlabQuadSlicer.sliceQuads(m.getQuads(top, side, rand, ModelData.EMPTY, null), UvMath.Half.TOP, tintOffset));
            }
            return out;
        }
    }

    private static final class SlabItemBakedModel extends BakedModelWrapper<BakedModel> {
        private final BlockState sourceState;

        SlabItemBakedModel(BakedModel original, BlockState sourceState) {
            super(original);
            this.sourceState = sourceState;
        }

        // the wrapper passes these on to the empty model, which would be drawn instead of this one
        @Override
        public BakedModel applyTransform(ItemDisplayContext context, PoseStack pose, boolean leftHand) {
            super.applyTransform(context, pose, leftHand);
            return this;
        }

        @Override
        public TextureAtlasSprite getParticleIcon() {
            return getParticleIcon(ModelData.EMPTY);
        }

        @Override
        public TextureAtlasSprite getParticleIcon(ModelData data) {
            return Minecraft.getInstance().getBlockRenderer().getBlockModel(sourceState).getParticleIcon(ModelData.EMPTY);
        }

        @Override
        public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
            return List.of(this);
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand, ModelData data, RenderType renderType) {
            BakedModel m = Minecraft.getInstance().getBlockRenderer().getBlockModel(sourceState);
            return SlabQuadSlicer.sliceQuads(m.getQuads(sourceState, side, rand, ModelData.EMPTY, renderType), UvMath.Half.BOTTOM, 0);
        }

        @Override
        public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand) {
            return getQuads(state, side, rand, ModelData.EMPTY, null);
        }
    }
}
