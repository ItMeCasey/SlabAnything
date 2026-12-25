package com.itmecasey.slabanything.mixin;

import com.google.gson.JsonParser;
import com.itmecasey.slabanything.common.ModObjects;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.resources.model.BlockStateModelLoader;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The slabs are made at startup, so no files exist for them. Each one gets an empty block model with the display angles of a
 * block; the loaders' model classes draw the source block over it.
 */
@Mixin(ModelManager.class)
public abstract class ModelManagerMixin {
    @Inject(method = "loadBlockModels", at = @At("RETURN"), cancellable = true)
    private static void slabanything$addItemModels(CallbackInfoReturnable<CompletableFuture<Map<ResourceLocation, BlockModel>>> cir) {
        cir.setReturnValue(cir.getReturnValue().thenApply(files -> {
            Map<ResourceLocation, BlockModel> all = new HashMap<>(files);
            for (String id : ModObjects.REGISTERED_SLAB_IDS) {
                all.computeIfAbsent(ModelBakery.MODEL_LISTER.idToFile(ResourceLocation.parse(id).withPrefix("item/")),
                    file -> BlockModel.fromString("{\"parent\":\"minecraft:block/block\"}"));
            }
            return all;
        }));
    }

    @Inject(method = "loadBlockStates", at = @At("RETURN"), cancellable = true)
    private static void slabanything$addBlockStates(
            CallbackInfoReturnable<CompletableFuture<Map<ResourceLocation, List<BlockStateModelLoader.LoadedJson>>>> cir) {
        cir.setReturnValue(cir.getReturnValue().thenApply(files -> {
            Map<ResourceLocation, List<BlockStateModelLoader.LoadedJson>> all = new HashMap<>(files);
            for (String id : ModObjects.REGISTERED_SLAB_IDS) {
                all.computeIfAbsent(BlockStateModelLoader.BLOCKSTATE_LISTER.idToFile(ResourceLocation.parse(id)),
                    file -> List.of(new BlockStateModelLoader.LoadedJson(ModObjects.MOD_ID,
                        JsonParser.parseString("{\"variants\":{\"\":{\"model\":\"minecraft:block/block\"}}}"))));
            }
            return all;
        }));
    }
}
