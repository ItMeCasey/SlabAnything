package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.List;

/**
 * 26.x BlockTintSource implementation delegating biome tinting to the underlying source block.
 */
public final class SlabColorHelper {
    public static final int TOP_TINT_INDEX = 1;

    private SlabColorHelper() {}

    public static List<BlockTintSource> createTintSources() {
        return List.of(new SlabTintSource(false), new SlabTintSource(true));
    }

    public static int getItemColor(ItemStack stack) {
        if (!SlabEligibilityCache.getConfig().inheritBiomeTint) {
            return -1;
        }
        BlockState sourceState = SlabAnythingItem.getSourceBlock(stack).defaultBlockState();
        BlockTintSource src = Minecraft.getInstance().getBlockColors().getTintSource(sourceState, 0);
        return src != null ? src.color(sourceState) : -1;
    }

    private interface TintLookup {
        int color(BlockTintSource source, BlockState state, BlockAndTintGetter level, BlockPos pos);
    }

    private static final class SlabTintSource implements BlockTintSource {
        private final boolean forTop;

        SlabTintSource(boolean forTop) {
            this.forTop = forTop;
        }

        @Override
        public int color(BlockState state) {
            return -1;
        }

        @Override
        public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            return tint(state, level, pos, BlockTintSource::colorInWorld);
        }

        // a grass block's particles are plain dirt
        @Override
        public int colorAsTerrainParticle(BlockState state, BlockAndTintGetter level, BlockPos pos) {
            return tint(state, level, pos, BlockTintSource::colorAsTerrainParticle);
        }

        private int tint(BlockState state, BlockAndTintGetter level, BlockPos pos, TintLookup lookup) {
            if (!SlabEligibilityCache.getConfig().inheritBiomeTint || level == null || pos == null) {
                return -1;
            }
            if (!(state.getBlock() instanceof SlabAnythingBlock slabBlock)) {
                return -1;
            }
            SlabType type = state.hasProperty(SlabAnythingBlock.TYPE) ? state.getValue(SlabAnythingBlock.TYPE) : SlabType.BOTTOM;
            BlockState sourceState = slabBlock.getSourceBlock().defaultBlockState();
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof AbstractSlabBlockEntity slabBe) {
                if (forTop && !slabBe.getTopBlockId().isEmpty()) {
                    sourceState = slabBe.getTopState();
                } else if (!forTop && type == SlabType.TOP && !slabBe.getTopBlockId().isEmpty()) {
                    sourceState = slabBe.getTopState();
                } else if (!forTop && !slabBe.getBottomBlockId().isEmpty()) {
                    sourceState = slabBe.getBottomState();
                }
            }

            BlockTintSource src = Minecraft.getInstance().getBlockColors().getTintSource(sourceState, 0);
            return src != null ? lookup.color(src, sourceState, level, pos) : -1;
        }
    }
}
