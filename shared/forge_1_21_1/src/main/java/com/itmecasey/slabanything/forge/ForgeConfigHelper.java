package com.itmecasey.slabanything.forge;

import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class ForgeConfigHelper {
    private ForgeConfigHelper() {}

    public static void register(FMLJavaModLoadingContext context) {
        context.getModEventBus().addListener((ModConfigEvent.Loading e) -> ForgeConfig.onConfigLoadOrReload(e.getConfig()));
        context.getModEventBus().addListener((ModConfigEvent.Reloading e) -> ForgeConfig.onConfigLoadOrReload(e.getConfig()));
    }
}
