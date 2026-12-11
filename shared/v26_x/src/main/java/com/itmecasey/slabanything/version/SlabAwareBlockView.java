package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.core.UvMath;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.level.material.FluidState;

/**
 * Wraps a BlockAndTintGetter during CTM / DynamicBlockStateModel evaluation so adjacent
 * slabs of the same source block appear as matching full blocks to connected-texture mods.
 */
public final class SlabAwareBlockView implements BlockAndTintGetter {
    private final BlockAndTintGetter delegate;
    private final BlockState selfSourceState;
    private final UvMath.Half selfHalf;

    public SlabAwareBlockView(BlockAndTintGetter delegate, BlockState selfSourceState, UvMath.Half selfHalf) {
        this.delegate = delegate;
        this.selfSourceState = selfSourceState;
        this.selfHalf = selfHalf;
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        BlockState real = delegate.getBlockState(pos);
        if (real.getBlock() instanceof SlabAnythingBlock neighborSlab) {
            SlabType nType = real.hasProperty(SlabAnythingBlock.TYPE) ? real.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            boolean sameHalfOrDouble = (nType == SlabType.DOUBLE)
                || (nType == SlabType.BOTTOM && selfHalf == UvMath.Half.BOTTOM)
                || (nType == SlabType.TOP && selfHalf == UvMath.Half.TOP);
            if (sameHalfOrDouble) {
                Block neighborSource = neighborSlab.getSourceBlock();
                if (delegate.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
                    if (selfHalf == UvMath.Half.BOTTOM && !slabBe.getBottomBlockId().isEmpty()) {
                        neighborSource = slabBe.getBottomState().getBlock();
                    } else if (selfHalf == UvMath.Half.TOP && !slabBe.getTopBlockId().isEmpty()) {
                        neighborSource = slabBe.getTopState().getBlock();
                    }
                }
                if (neighborSource == selfSourceState.getBlock()) {
                    return selfSourceState;
                }
            }
        }
        return real;
    }

    @Override
    public FluidState getFluidState(BlockPos pos) {
        return delegate.getFluidState(pos);
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        return delegate.getBlockEntity(pos);
    }

    @Override
    public int getHeight() {
        return delegate.getHeight();
    }

    @Override
    public int getMinY() {
        return delegate.getMinY();
    }

    @Override
    public CardinalLighting cardinalLighting() {
        return delegate.cardinalLighting();
    }

    @Override
    public int getBlockTint(BlockPos pos, ColorResolver resolver) {
        return delegate.getBlockTint(pos, resolver);
    }

    @Override
    public LevelLightEngine getLightEngine() {
        return delegate.getLightEngine();
    }

    @Override
    public float getShade(Direction dir, boolean shade) {
        return delegate.getShade(dir, shade);
    }
}
