package com.itmecasey.slabanything.version;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * 26.x BlockEntity implementation using ValueInput/ValueOutput serialization.
 */
public class SlabAnythingBlockEntity extends AbstractSlabBlockEntity {

    public SlabAnythingBlockEntity(BlockPos pos, BlockState state) {
        super(ModObjects.SLAB_BLOCK_ENTITY.get(), pos, state);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putString(TAG_BOTTOM, bottomBlockId);
        output.putString(TAG_TOP, topBlockId);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        bottomBlockId = input.getStringOr(TAG_BOTTOM, "");
        topBlockId = input.getStringOr(TAG_TOP, "");
        if (level != null && level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_ALL);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
