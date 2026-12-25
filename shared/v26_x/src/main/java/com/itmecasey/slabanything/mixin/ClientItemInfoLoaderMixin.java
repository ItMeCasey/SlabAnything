package com.itmecasey.slabanything.mixin;

import com.itmecasey.slabanything.common.ModObjects;
import net.minecraft.client.renderer.item.ClientItem;
import net.minecraft.client.renderer.item.EmptyModel;
import net.minecraft.client.resources.model.ClientItemInfoLoader;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** The slabs are made at startup, so no files exist for their items. Each gets an empty model, which the loaders' code replaces. */
@Mixin(ClientItemInfoLoader.class)
public abstract class ClientItemInfoLoaderMixin {
    @Inject(method = "scheduleLoad", at = @At("RETURN"), cancellable = true)
    private static void slabanything$addItems(CallbackInfoReturnable<CompletableFuture<ClientItemInfoLoader.LoadedClientInfos>> cir) {
        cir.setReturnValue(cir.getReturnValue().thenApply(infos -> {
            Map<Identifier, ClientItem> all = new HashMap<>(infos.contents());
            for (String id : ModObjects.REGISTERED_SLAB_IDS) {
                all.putIfAbsent(Identifier.parse(id), new ClientItem(new EmptyModel.Unbaked(), ClientItem.Properties.DEFAULT));
            }
            return new ClientItemInfoLoader.LoadedClientInfos(all);
        }));
    }
}
