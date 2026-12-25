package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.core.UvMath;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * 26.3+ dynamic ItemModel that slices the source block's quads into a bottom half-slab.
 */
public final class SlabItemModel implements ItemModel {
    private static final Direction[] DIRS_AND_NULL = {
        Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null
    };

    private static final ItemTransform THIRD_PERSON = new ItemTransform(
        new Vector3f(75, 45, 0), new Vector3f(0, 2.5f / 16f, 0), new Vector3f(0.375f, 0.375f, 0.375f)
    );
    @SuppressWarnings("deprecation") // Forge adds one that also takes modded views; this is the one every loader has
    private static final ItemTransforms BLOCK_TRANSFORMS = new ItemTransforms(
        THIRD_PERSON,
        THIRD_PERSON,
        new ItemTransform(new Vector3f(0, 225, 0), new Vector3f(0, 0, 0), new Vector3f(0.4f, 0.4f, 0.4f)),
        new ItemTransform(new Vector3f(0, 45, 0), new Vector3f(0, 0, 0), new Vector3f(0.4f, 0.4f, 0.4f)),
        ItemTransform.NO_TRANSFORM,
        new ItemTransform(new Vector3f(30, 225, 0), new Vector3f(0, 0, 0), new Vector3f(0.625f, 0.625f, 0.625f)),
        new ItemTransform(new Vector3f(0, 0, 0), new Vector3f(0, 3f / 16f, 0), new Vector3f(0.25f, 0.25f, 0.25f)),
        new ItemTransform(new Vector3f(0, 0, 0), new Vector3f(0, 0, 0), new Vector3f(0.5f, 0.5f, 0.5f)),
        ItemTransform.NO_TRANSFORM
    );

    private final Block sourceBlock;

    public SlabItemModel(Block sourceBlock) {
        this.sourceBlock = sourceBlock;
    }

    @Override
    public void update(ItemStackRenderState renderState, ItemStack stack, ItemModelResolver resolver,
                       ItemDisplayContext displayContext, ClientLevel level, ItemOwner owner, int seed) {
        renderState.appendModelIdentityElement(sourceBlock);
        BlockState sourceState = sourceBlock.defaultBlockState();
        BlockStateModel sourceModel = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(sourceState);

        List<BlockStateModelPart> parts = new ArrayList<>();
        ModelParts.collect(sourceModel, sourceState, RandomSource.create(42L), parts);

        List<BakedQuad> sliced = new ArrayList<>();
        boolean hasTint = false;
        boolean animated = (ModelParts.flags(sourceModel, sourceState) & 2) != 0;
        for (BlockStateModelPart part : parts) {
            for (Direction dir : DIRS_AND_NULL) {
                for (BakedQuad quad : part.getQuads(dir)) {
                    if (quad.materialInfo().tintIndex() >= 0) {
                        hasTint = true;
                    }
                    if (!animated && quad.materialInfo().sprite() != null
                        && quad.materialInfo().sprite().contents().isAnimated()) {
                        animated = true;
                    }
                    sliced.add(SlabQuadSlicer.sliceQuad(quad, UvMath.Half.BOTTOM, 0, false));
                }
            }
        }

        if (animated) {
            renderState.setAnimated();
        }
        ItemStackRenderState.LayerRenderState layer = renderState.newLayer();
        layer.setQuads(ItemQuads.split(sliced));
        layer.setUsesBlockLight(true);
        layer.setParticleMaterial(ModelParts.particle(sourceModel, sourceState));
        layer.setItemTransform(BLOCK_TRANSFORMS.getTransform(displayContext));
        if (hasTint) {
            int color = SlabColorHelper.getItemColor(stack);
            if (color != -1) {
                layer.tintLayers().add(color);
            }
        }
    }
}
