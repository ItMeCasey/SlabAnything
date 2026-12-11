package com.itmecasey.slabanything.mixin;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabAnythingBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityType.class)
public abstract class BlockEntityTypeMixin {
    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    private void slabanything$allowAllSlabBlocks(BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (ModObjects.SLAB_BLOCK_ENTITY != null
            && (Object) this == ModObjects.SLAB_BLOCK_ENTITY.get()
            && state.getBlock() instanceof SlabAnythingBlock) {
            cir.setReturnValue(true);
        }
    }
}
