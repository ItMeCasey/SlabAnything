package com.itmecasey.slabanything.common;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Shared base BlockEntity storing the bottom and top source block IDs for a placed slab.
 * Version-specific subclasses handle NBT (1.21.1) vs ValueInput/ValueOutput (26.x) serialization.
 */
public abstract class AbstractSlabBlockEntity extends BlockEntity {
    public static final String TAG_BOTTOM = "BottomBlock";
    public static final String TAG_TOP = "TopBlock";

    protected String bottomBlockId = "";
    protected String topBlockId = "";

    protected AbstractSlabBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public String getBottomBlockId() {
        return bottomBlockId;
    }

    public String getTopBlockId() {
        return topBlockId;
    }

    public void setBottomBlockId(String id) {
        this.bottomBlockId = id == null ? "" : id;
        setChanged();
        syncToClient();
    }

    public void setTopBlockId(String id) {
        this.topBlockId = id == null ? "" : id;
        setChanged();
        syncToClient();
    }

    public void setBlocks(String bottomId, String topId) {
        this.bottomBlockId = bottomId == null ? "" : bottomId;
        this.topBlockId = topId == null ? "" : topId;
        setChanged();
        syncToClient();
    }

    public BlockState getBottomState() {
        return resolveState(bottomBlockId);
    }

    public BlockState getTopState() {
        return resolveState(topBlockId);
    }

    private static BlockState resolveState(String id) {
        if (id == null || id.isEmpty()) {
            return Blocks.STONE.defaultBlockState();
        }
        Block block = VersionBridge.INSTANCE.getBlockById(id);
        return block == Blocks.AIR ? Blocks.STONE.defaultBlockState() : block.defaultBlockState();
    }

    protected void syncToClient() {
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
        }
    }
}
