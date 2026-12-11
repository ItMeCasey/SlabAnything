package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public class SlabAnythingBlockImpl extends SlabAnythingBlock {
    public SlabAnythingBlockImpl(Properties properties, Block sourceBlock) {
        super(properties, sourceBlock);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SlabAnythingBlockEntity(pos, state);
    }

    @Override
    protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        Block source = getSourceBlock();
        if (state.getValue(TYPE) == SlabType.DOUBLE && level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
            Block bottom = slabBe.getBottomBlockId().isEmpty() ? source : slabBe.getBottomState().getBlock();
            Block top = slabBe.getTopBlockId().isEmpty() ? source : slabBe.getTopState().getBlock();
            if (level instanceof net.minecraft.world.level.Level lvl && lvl.isClientSide()) {
                HitResult hit = Minecraft.getInstance().hitResult;
                if (hit instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK && bhr.getBlockPos().equals(pos)) {
                    source = (bhr.getLocation().y - pos.getY() >= 0.5) ? top : bottom;
                } else {
                    source = bottom;
                }
            } else {
                source = bottom;
            }
        }
        ItemStack stack = SlabAnythingItem.createStack(source, 1);
        return stack.isEmpty() ? super.getCloneItemStack(level, pos, state, includeData) : stack;
    }
}
