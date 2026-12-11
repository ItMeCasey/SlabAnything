package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.SlabAnythingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class SlabAnythingBlockImpl extends SlabAnythingBlock {
    public SlabAnythingBlockImpl(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SlabAnythingBlockEntity(pos, state);
    }
}
