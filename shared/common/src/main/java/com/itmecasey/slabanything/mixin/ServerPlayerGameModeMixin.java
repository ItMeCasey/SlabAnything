package com.itmecasey.slabanything.mixin;

import com.itmecasey.slabanything.common.AbstractSlabBlockEntity;
import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import com.itmecasey.slabanything.common.SlabAnythingItem;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import com.itmecasey.slabanything.common.VersionBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {
    @Shadow
    protected ServerLevel level;
    @Shadow
    @Final
    protected ServerPlayer player;

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void slabanything$breakSingleHalf(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!SlabEligibilityCache.getConfig().slabSave) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SlabAnythingBlock slabBlock)) {
            return;
        }
        if (state.getValue(SlabAnythingBlock.TYPE) != SlabType.DOUBLE) {
            return;
        }

        double reach = player.blockInteractionRange();
        Vec3 eye = player.getEyePosition(1.0F);
        Vec3 end = eye.add(player.getViewVector(1.0F).scale(reach));
        BlockHitResult hit = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        boolean minedTop = (hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(pos))
            ? (hit.getLocation().y - pos.getY() >= 0.5)
            : true;

        Block bottomSource = slabBlock.getSourceBlock();
        Block topSource = bottomSource;
        if (level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
            if (!slabBe.getBottomBlockId().isEmpty()) {
                bottomSource = slabBe.getBottomState().getBlock();
            }
            if (!slabBe.getTopBlockId().isEmpty()) {
                topSource = slabBe.getTopState().getBlock();
            }
        }

        Block minedSource = minedTop ? topSource : bottomSource;
        Block remainingSource = minedTop ? bottomSource : topSource;

        SlabAnythingBlock remainingSlabBlock = ModObjects.SLAB_BLOCKS.getOrDefault(remainingSource, slabBlock);
        SlabType remainingType = minedTop ? SlabType.BOTTOM : SlabType.TOP;
        int remainingLight = SlabEligibilityCache.getConfig().inheritLightLevel
            ? Math.max(0, Math.min(15, VersionBridge.INSTANCE.getLightEmission(remainingSource.defaultBlockState())))
            : 0;

        if (!player.isCreative()) {
            ItemStack drop = SlabAnythingItem.createStack(minedSource, 1);
            if (!drop.isEmpty()) {
                Block.popResource(level, pos, drop);
            }
        }

        level.levelEvent(player, 2001, pos, Block.getId(minedSource.defaultBlockState()));

        BlockState newState = remainingSlabBlock.defaultBlockState()
            .setValue(SlabAnythingBlock.TYPE, remainingType)
            .setValue(SlabAnythingBlock.WATERLOGGED, false)
            .setValue(SlabAnythingBlock.LIGHT, remainingLight);
        level.setBlock(pos, newState, Block.UPDATE_ALL);

        if (level.getBlockEntity(pos) instanceof AbstractSlabBlockEntity slabBe) {
            String remId = VersionBridge.INSTANCE.getBlockId(remainingSource);
            if (remainingType == SlabType.BOTTOM) {
                slabBe.setBlocks(remId, "");
            } else {
                slabBe.setBlocks("", remId);
            }
        }

        cir.setReturnValue(true);
    }
}
