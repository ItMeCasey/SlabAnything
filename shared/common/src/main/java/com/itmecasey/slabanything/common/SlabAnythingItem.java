package com.itmecasey.slabanything.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

/**
 * Per-block slab item bound to its own SlabAnythingBlock and source Block.
 */
public class SlabAnythingItem extends Item {
    private final SlabAnythingBlock slabBlock;

    public SlabAnythingItem(SlabAnythingBlock slabBlock, Properties properties) {
        super(properties);
        this.slabBlock = slabBlock;
    }

    public SlabAnythingBlock getSlabBlock() {
        return slabBlock;
    }

    public Block getSourceBlock() {
        return slabBlock.getSourceBlock();
    }

    public static ItemStack createStack(String blockId, int count) {
        if (blockId == null || blockId.isEmpty()) {
            return ItemStack.EMPTY;
        }
        Block block = VersionBridge.INSTANCE.getBlockById(blockId);
        return block == Blocks.AIR ? ItemStack.EMPTY : createStack(block, count);
    }

    public static ItemStack createStack(Block sourceBlock, int count) {
        SlabAnythingItem item = ModObjects.SLAB_ITEMS.get(sourceBlock);
        return item == null ? ItemStack.EMPTY : new ItemStack(item, count);
    }

    public static Block getSourceBlock(ItemStack stack) {
        if (!stack.isEmpty() && stack.getItem() instanceof SlabAnythingItem slabItem) {
            return slabItem.getSourceBlock();
        }
        return Blocks.STONE;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("item.slabanything.slab_named", getSourceBlock().getName());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        Direction face = context.getClickedFace();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        Block sourceBlock = getSourceBlock();
        String sourceId = VersionBridge.INSTANCE.getBlockId(sourceBlock);

        if (!SlabEligibilityCache.isEligible(sourceBlock)) {
            return InteractionResult.FAIL;
        }

        BlockState clickedState = level.getBlockState(clickedPos);
        if (clickedState.getBlock() instanceof SlabAnythingBlock existingBlock) {
            SlabType existingType = clickedState.getValue(SlabAnythingBlock.TYPE);
            if ((existingType == SlabType.BOTTOM && face == Direction.UP)
                || (existingType == SlabType.TOP && face == Direction.DOWN)) {
                return tryMergeDouble(level, clickedPos, clickedState, existingBlock, existingType, sourceId, sourceBlock, player, stack);
            }
        }

        BlockPos placePos = clickedState.canBeReplaced(new BlockPlaceContext(context)) ? clickedPos : clickedPos.relative(face);
        BlockState existingAtPlace = level.getBlockState(placePos);
        if (existingAtPlace.getBlock() instanceof SlabAnythingBlock existingBlock) {
            SlabType existingType = existingAtPlace.getValue(SlabAnythingBlock.TYPE);
            if (existingType != SlabType.DOUBLE) {
                return tryMergeDouble(level, placePos, existingAtPlace, existingBlock, existingType, sourceId, sourceBlock, player, stack);
            }
            return InteractionResult.FAIL;
        }

        if (!existingAtPlace.canBeReplaced(new BlockPlaceContext(context))) {
            return InteractionResult.FAIL;
        }

        Vec3 hit = context.getClickLocation();
        double relY = hit.y - placePos.getY();
        SlabType placeType = (face == Direction.DOWN || (face != Direction.UP && relY > 0.5))
            ? SlabType.TOP
            : SlabType.BOTTOM;

        FluidState fluid = level.getFluidState(placePos);
        int light = SlabEligibilityCache.getConfig().inheritLightLevel
            ? Math.max(0, Math.min(15, VersionBridge.INSTANCE.getLightEmission(sourceBlock.defaultBlockState())))
            : 0;

        BlockState newState = slabBlock.defaultBlockState()
            .setValue(SlabAnythingBlock.TYPE, placeType)
            .setValue(SlabAnythingBlock.WATERLOGGED, fluid.getType() == Fluids.WATER)
            .setValue(SlabAnythingBlock.LIGHT, light);

        if (!level.isClientSide()) {
            level.setBlock(placePos, newState, Block.UPDATE_ALL);
            if (level.getBlockEntity(placePos) instanceof AbstractSlabBlockEntity slabBe) {
                if (placeType == SlabType.BOTTOM) {
                    slabBe.setBlocks(sourceId, "");
                } else {
                    slabBe.setBlocks("", sourceId);
                }
            }
            VersionBridge.INSTANCE.playPlaceSound(level, placePos, sourceBlock, player);
            if (player == null || !player.isCreative()) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult tryMergeDouble(
        Level level, BlockPos pos, BlockState existingState, SlabAnythingBlock existingBlock,
        SlabType existingType, String sourceId, Block sourceBlock, Player player, ItemStack stack
    ) {
        boolean isSame = existingBlock.getSourceBlock() == sourceBlock;
        if (!SlabEligibilityCache.getConfig().allowMixedDoubleSlabs && !isSame) {
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
            String existingId = VersionBridge.INSTANCE.getBlockId(existingBlock.getSourceBlock());
            if (level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
                if (existingType == SlabType.BOTTOM) {
                    slabBe.setBlocks(existingId, sourceId);
                } else {
                    slabBe.setBlocks(sourceId, existingId);
                }
            }
            int light = Math.max(
                existingState.getValue(SlabAnythingBlock.LIGHT),
                SlabEligibilityCache.getConfig().inheritLightLevel
                    ? Math.max(0, Math.min(15, VersionBridge.INSTANCE.getLightEmission(sourceBlock.defaultBlockState())))
                    : 0
            );
            BlockState doubleState = existingState
                .setValue(SlabAnythingBlock.TYPE, SlabType.DOUBLE)
                .setValue(SlabAnythingBlock.WATERLOGGED, false)
                .setValue(SlabAnythingBlock.LIGHT, light);
            level.setBlock(pos, doubleState, Block.UPDATE_ALL);
            VersionBridge.INSTANCE.playPlaceSound(level, pos, sourceBlock, player);
            if (player == null || !player.isCreative()) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }
}
