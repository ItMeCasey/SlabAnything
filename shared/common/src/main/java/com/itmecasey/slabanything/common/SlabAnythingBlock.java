package com.itmecasey.slabanything.common;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * Universal slab block bound to a specific source block, with optional BlockEntity
 * for mixed double slabs.
 */
public abstract class SlabAnythingBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
    public static final EnumProperty<SlabType> TYPE = BlockStateProperties.SLAB_TYPE;
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final IntegerProperty LIGHT = IntegerProperty.create("light", 0, 15);

    protected static final VoxelShape BOTTOM_AABB = Block.box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0);
    protected static final VoxelShape TOP_AABB = Block.box(0.0, 8.0, 0.0, 16.0, 16.0, 16.0);

    private final Block sourceBlock;

    protected SlabAnythingBlock(Properties properties, Block sourceBlock) {
        super(properties);
        this.sourceBlock = sourceBlock;
        registerDefaultState(defaultBlockState()
            .setValue(TYPE, SlabType.BOTTOM)
            .setValue(WATERLOGGED, false)
            .setValue(LIGHT, 0));
    }

    public Block getSourceBlock() {
        return sourceBlock;
    }

    @Override
    public MutableComponent getName() {
        return Component.translatable("block.slabanything.slab_named", sourceBlock.getName());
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
        BlockState ref = getAimedSourceState(state, player, level, pos);
        if (ref != null) {
            return ref.getDestroyProgress(player, level, pos);
        }
        return super.getDestroyProgress(state, player, level, pos);
    }

    private static BlockState getAimedSourceState(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        if (state.getValue(TYPE) == SlabType.DOUBLE && SlabEligibilityCache.getConfig().slabSave && player != null) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof AbstractSlabBlockEntity slabBe
                && (!slabBe.getBottomBlockId().isEmpty() || !slabBe.getTopBlockId().isEmpty())) {
                double reach = player.blockInteractionRange();
                Vec3 eye = player.getEyePosition(1.0F);
                Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
                BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
                boolean aimedTop = hit.getType() == HitResult.Type.BLOCK
                    && hit.getBlockPos().equals(pos)
                    && (hit.getLocation().y - pos.getY() >= 0.5);
                if (aimedTop && !slabBe.getTopBlockId().isEmpty()) {
                    return slabBe.getTopState();
                }
                if (!aimedTop && !slabBe.getBottomBlockId().isEmpty()) {
                    return slabBe.getBottomState();
                }
            }
        }
        return getPrimarySourceState(state, level, pos);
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
        SlabType type = state.getValue(TYPE);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof AbstractSlabBlockEntity slabBe
            && (!slabBe.getBottomBlockId().isEmpty() || !slabBe.getTopBlockId().isEmpty())) {
            if ((type == SlabType.BOTTOM || type == SlabType.DOUBLE) && !slabBe.getBottomBlockId().isEmpty()) {
                drops.add(SlabAnythingItem.createStack(slabBe.getBottomBlockId(), 1));
            }
            if ((type == SlabType.TOP || type == SlabType.DOUBLE) && !slabBe.getTopBlockId().isEmpty()) {
                drops.add(SlabAnythingItem.createStack(slabBe.getTopBlockId(), 1));
            }
            return drops;
        }
        if (state.getBlock() instanceof SlabAnythingBlock slabBlock) {
            int count = (type == SlabType.DOUBLE) ? 2 : 1;
            ItemStack stack = SlabAnythingItem.createStack(slabBlock.getSourceBlock(), count);
            if (!stack.isEmpty()) {
                drops.add(stack);
            }
        }
        return drops;
    }

    public static int computeLightLevel(BlockState state, BlockGetter level, BlockPos pos) {
        if (!SlabEligibilityCache.getConfig().inheritLightLevel) {
            return 0;
        }
        SlabType type = state.getValue(TYPE);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof AbstractSlabBlockEntity slabBe
            && (!slabBe.getBottomBlockId().isEmpty() || !slabBe.getTopBlockId().isEmpty())) {
            int light = 0;
            if ((type == SlabType.BOTTOM || type == SlabType.DOUBLE) && !slabBe.getBottomBlockId().isEmpty()) {
                light = Math.max(light, VersionBridge.INSTANCE.getLightEmission(slabBe.getBottomState()));
            }
            if ((type == SlabType.TOP || type == SlabType.DOUBLE) && !slabBe.getTopBlockId().isEmpty()) {
                light = Math.max(light, VersionBridge.INSTANCE.getLightEmission(slabBe.getTopState()));
            }
            return Math.max(0, Math.min(15, light));
        }
        if (state.getBlock() instanceof SlabAnythingBlock slabBlock) {
            return Math.max(0, Math.min(15, VersionBridge.INSTANCE.getLightEmission(slabBlock.getSourceBlock().defaultBlockState())));
        }
        return 0;
    }

    public static BlockState getPrimarySourceState(BlockState state, BlockGetter level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof AbstractSlabBlockEntity slabBe
            && (!slabBe.getBottomBlockId().isEmpty() || !slabBe.getTopBlockId().isEmpty())) {
            SlabType type = state.getValue(TYPE);
            if (type == SlabType.TOP && !slabBe.getTopBlockId().isEmpty()) {
                return slabBe.getTopState();
            }
            if (!slabBe.getBottomBlockId().isEmpty()) {
                return slabBe.getBottomState();
            }
        }
        if (state.getBlock() instanceof SlabAnythingBlock slabBlock) {
            return slabBlock.getSourceBlock().defaultBlockState();
        }
        return null;
    }
}
