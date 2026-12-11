package com.itmecasey.slabanything.common;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Universal slab block that can represent any eligible block in bottom, top, or mixed-double form.
 */
public abstract class SlabAnythingBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
    public static final EnumProperty<SlabType> TYPE = BlockStateProperties.SLAB_TYPE;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);

    protected static final VoxelShape BOTTOM_AABB = Block.box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0);
    protected static final VoxelShape TOP_AABB = Block.box(0.0, 8.0, 0.0, 16.0, 16.0, 16.0);

    protected SlabAnythingBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
            .setValue(TYPE, SlabType.BOTTOM)
            .setValue(WATERLOGGED, false)
            .setValue(LIGHT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TYPE, WATERLOGGED, LIGHT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(TYPE)) {
            case DOUBLE -> Shapes.block();
            case TOP -> TOP_AABB;
            case BOTTOM -> BOTTOM_AABB;
        };
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return state.getValue(TYPE) != SlabType.DOUBLE;
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockState ref = getPrimarySourceState(state, level, pos);
        if (ref != null) {
            return ref.getDestroyProgress(player, level, pos);
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public float getExplosionResistance() {
        return super.getExplosionResistance();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide() && SlabEligibilityCache.getConfig().inheritPhysics) {
            BlockState ref = getPrimarySourceState(state, level, pos);
            if (ref != null && VersionBridge.INSTANCE.isFallingBlock(ref.getBlock())) {
                VersionBridge.INSTANCE.checkFall(level, pos, state, ref);
            }
        }
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide() && !player.isCreative()) {
            List<ItemStack> drops = collectSlabDrops(state, level, pos);
            for (ItemStack drop : drops) {
                popResource(level, pos, drop);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    public static List<ItemStack> collectSlabDrops(BlockState state, BlockGetter level, BlockPos pos) {
        List<ItemStack> drops = new ArrayList<>();
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof AbstractSlabBlockEntity slabBe)) {
            return drops;
        }
        SlabType type = state.getValue(TYPE);
        if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
            String bottomId = slabBe.getBottomBlockId();
            if (!bottomId.isEmpty()) {
                drops.add(SlabAnythingItem.createStack(bottomId, 1));
            }
        }
        if (type == SlabType.TOP || type == SlabType.DOUBLE) {
            String topId = slabBe.getTopBlockId();
            if (!topId.isEmpty()) {
                drops.add(SlabAnythingItem.createStack(topId, 1));
            }
        }
        return drops;
    }

    public static int computeLightLevel(BlockState state, BlockGetter level, BlockPos pos) {
        if (!SlabEligibilityCache.getConfig().inheritLightLevel) {
            return 0;
        }
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof AbstractSlabBlockEntity slabBe)) {
            return 0;
        }
        SlabType type = state.getValue(TYPE);
        int light = 0;
        if (type == SlabType.BOTTOM || type == SlabType.DOUBLE) {
            light = Math.max(light, VersionBridge.INSTANCE.getLightEmission(slabBe.getBottomState()));
        }
        if (type == SlabType.TOP || type == SlabType.DOUBLE) {
            light = Math.max(light, VersionBridge.INSTANCE.getLightEmission(slabBe.getTopState()));
        }
        return Math.max(0, Math.min(15, light));
    }

    public static BlockState getPrimarySourceState(BlockState state, BlockGetter level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof AbstractSlabBlockEntity slabBe)) {
            return null;
        }
        SlabType type = state.getValue(TYPE);
        if (type == SlabType.TOP) {
            return slabBe.getTopState();
        }
        return slabBe.getBottomState();
    }
}
