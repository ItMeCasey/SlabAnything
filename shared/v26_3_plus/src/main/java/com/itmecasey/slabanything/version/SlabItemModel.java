package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.core.UvMath;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4fc;

import java.util.ArrayList;
import java.util.List;

/**
 * 26.x dynamic ItemModel that slices the source block's quads into a bottom half-slab.
 */
public final class SlabItemModel implements ItemModel {
    private static final Direction[] DIRS_AND_NULL = {
        Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null
    };

    private final ItemTransforms transforms;

    private SlabItemModel(ItemTransforms transforms) {
        this.transforms = transforms;
    }

    @Override
    public void update(ItemStackRenderState renderState, ItemStack stack, ItemModelResolver resolver,
                       ItemDisplayContext displayContext, ClientLevel level, ItemOwner owner, int seed) {
        BlockState sourceState = SlabAnythingItem.getSourceBlock(stack).defaultBlockState();
        BlockStateModel sourceModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(sourceState);

        List<BlockStateModelPart> parts = new ArrayList<>();
        sourceModel.collectParts(RandomSource.create(42L), parts);

        List<BakedQuad> sliced = new ArrayList<>();
        boolean hasTint = false;
        for (BlockStateModelPart part : parts) {
            for (Direction dir : DIRS_AND_NULL) {
                for (BakedQuad quad : part.getQuads(dir)) {
                    if (quad.materialInfo().tintIndex() >= 0) {
                        hasTint = true;
                    }
                    sliced.add(SlabQuadSlicer.sliceQuad(quad, UvMath.Half.BOTTOM, 0));
                }
            }
        }

        ItemStackRenderState.LayerRenderState layer = renderState.newLayer();
        layer.setQuads(ItemQuads.split(sliced));
        layer.setUsesBlockLight(true);
        layer.setParticleMaterial(sourceModel.particleMaterial());
        if (transforms != null) {
            layer.setItemTransform(transforms.getTransform(displayContext));
        }
        if (hasTint) {
            int color = SlabColorHelper.getItemColor(stack);
            if (color != -1) {
                layer.tintLayers().add(color);
            }
        }
    }

    public static final class Unbaked implements ItemModel.Unbaked {
        public static final Unbaked INSTANCE = new Unbaked();
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(INSTANCE);

        private Unbaked() {}

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(Resolver resolver) {
            resolver.markDependency(Identifier.withDefaultNamespace("block/block"));
        }

        @Override
        public ItemModel bake(BakingContext context, Matrix4fc transformation) {
            ItemTransforms transforms = context.blockModelBaker()
                .getModel(Identifier.withDefaultNamespace("block/block"))
                .getTopTransforms();
            return new SlabItemModel(transforms);
        }
    }
}
