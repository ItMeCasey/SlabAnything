package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SlabEligibilityCache;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Delegates block and item biome tinting to the underlying source block.
 * Top-half quads in double slabs offset their tintIndex by +100 so mixed slabs tint independently.
 */
public final class SlabColorHelper {
    public static final int TOP_TINT_OFFSET = 100;

    private SlabColorHelper() {}

    public static int getBlockColor(BlockState state, BlockAndTintGetter level, BlockPos pos, int tintIndex) {
        if (!SlabEligibilityCache.getConfig().inheritBiomeTint || level == null || pos == null) {
            return -1;
        }
        if (!(state.getBlock() instanceof SlabAnythingBlock slabBlock)) {
            return -1;
        }
        BlockState sourceState = slabBlock.getSourceBlock().defaultBlockState();
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof AbstractSlabBlockEntity slabBe) {
            if (tintIndex >= TOP_TINT_OFFSET) {
                BlockState topState = slabBe.getTopBlockId().isEmpty() ? sourceState : slabBe.getTopState();
                return Minecraft.getInstance().getBlockColors().getColor(topState, level, pos, tintIndex - TOP_TINT_OFFSET);
            }
            SlabType type = state.hasProperty(SlabAnythingBlock.TYPE) ? state.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            if (type == SlabType.TOP && !slabBe.getTopBlockId().isEmpty()) {
                sourceState = slabBe.getTopState();
            } else if (!slabBe.getBottomBlockId().isEmpty()) {
                sourceState = slabBe.getBottomState();
            }
        } else if (tintIndex >= TOP_TINT_OFFSET) {
            return Minecraft.getInstance().getBlockColors().getColor(sourceState, level, pos, tintIndex - TOP_TINT_OFFSET);
        }
        return Minecraft.getInstance().getBlockColors().getColor(sourceState, level, pos, tintIndex);
    }

    public static int getItemColor(ItemStack stack, int tintIndex) {
        if (!SlabEligibilityCache.getConfig().inheritBiomeTint) {
            return -1;
        }
        Block sourceBlock = SlabAnythingItem.getSourceBlock(stack);
        return Minecraft.getInstance().getBlockColors().getColor(sourceBlock.defaultBlockState(), null, null, tintIndex);
    }
}
