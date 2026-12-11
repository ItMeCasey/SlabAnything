package com.itmecasey.slabanything.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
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
 * Universal slab item storing the source block ID in a DataComponent.
 */
public class SlabAnythingItem extends Item {

    public SlabAnythingItem(Properties properties) {
        super(properties);
    }

    public static ItemStack createStack(String blockId, int count) {
        ItemStack stack = new ItemStack(ModObjects.SLAB_ITEM.get(), count);
        if (blockId != null && !blockId.isEmpty()) {
            DataComponentType<String> comp = ModObjects.SLAB_BLOCK_COMPONENT.get();
            stack.set(comp, blockId);
        }
        return stack;
    }

    public static ItemStack createStack(Block block, int count) {
        return createStack(VersionBridge.INSTANCE.getBlockId(block), count);
    }

    public static String getSourceBlockId(ItemStack stack) {
        if (stack.isEmpty() || ModObjects.SLAB_BLOCK_COMPONENT == null) {
            return "minecraft:stone";
        }
        String id = stack.get(ModObjects.SLAB_BLOCK_COMPONENT.get());
        return (id == null || id.isEmpty()) ? "minecraft:stone" : id;
    }

    public static Block getSourceBlock(ItemStack stack) {
        Block block = VersionBridge.INSTANCE.getBlockById(getSourceBlockId(stack));
        return block == Blocks.AIR ? Blocks.STONE : block;
    }

    @Override
    public Component getName(ItemStack stack) {
        Block source = getSourceBlock(stack);
        return Component.translatable("item.slabanything.slab_named", source.getName());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clickedPos = context.getClickedPos();
        Direction face = context.getClickedFace();
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        String sourceId = getSourceBlockId(stack);
        Block sourceBlock = getSourceBlock(stack);

        if (!SlabEligibilityCache.isEligible(sourceBlock) && !sourceId.equals("minecraft:stone")) {
            return InteractionResult.FAIL;
        }

        BlockState clickedState = level.getBlockState(clickedPos);
        if (clickedState.is(ModObjects.SLAB_BLOCK.get())) {
            SlabType existingType = clickedState.getValue(SlabAnythingBlock.TYPE);
            if ((existingType == SlabType.BOTTOM && face == Direction.UP)
                || (existingType == SlabType.TOP && face == Direction.DOWN)) {
                return tryMergeDouble(level, clickedPos, clickedState, existingType, sourceId, sourceBlock, player, stack);
            }
        }

        BlockPos placePos = clickedState.canBeReplaced(new BlockPlaceContext(context)) ? clickedPos : clickedPos.relative(face);
        BlockState existingAtPlace = level.getBlockState(placePos);
        if (existingAtPlace.is(ModObjects.SLAB_BLOCK.get())) {
            SlabType existingType = existingAtPlace.getValue(SlabAnythingBlock.TYPE);
            if (existingType != SlabType.DOUBLE) {
                return tryMergeDouble(level, placePos, existingAtPlace, existingType, sourceId, sourceBlock, player, stack);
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

        BlockState newState = ModObjects.SLAB_BLOCK.get().defaultBlockState()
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
            playPlaceSound(level, placePos, sourceBlock, player);
            if (player == null || !player.isCreative()) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private InteractionResult tryMergeDouble(
        Level level, BlockPos pos, BlockState existingState, SlabType existingType,
        String sourceId, Block sourceBlock, Player player, ItemStack stack
    ) {
        if (!(level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe)) {
            return InteractionResult.FAIL;
        }
        String existingId = existingType == SlabType.BOTTOM ? slabBe.getBottomBlockId() : slabBe.getTopBlockId();
        if (!SlabEligibilityCache.getConfig().allowMixedDoubleSlabs && !existingId.equals(sourceId)) {
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide()) {
            if (existingType == SlabType.BOTTOM) {
                slabBe.setTopBlockId(sourceId);
            } else {
                slabBe.setBottomBlockId(sourceId);
            }
            int light = SlabAnythingBlock.computeLightLevel(
                existingState.setValue(SlabAnythingBlock.TYPE, SlabType.DOUBLE), level, pos
            );
            BlockState doubleState = existingState
                .setValue(SlabAnythingBlock.TYPE, SlabType.DOUBLE)
                .setValue(SlabAnythingBlock.WATERLOGGED, false)
                .setValue(SlabAnythingBlock.LIGHT, light);
            level.setBlock(pos, doubleState, Block.UPDATE_ALL);
            playPlaceSound(level, pos, sourceBlock, player);
            if (player == null || !player.isCreative()) {
                stack.shrink(1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void playPlaceSound(Level level, BlockPos pos, Block sourceBlock, Player player) {
        VersionBridge.INSTANCE.playPlaceSound(level, pos, sourceBlock, player);
    }
}
