package com.itmecasey.slabanything.forge;

import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class ForgeConfigHelper {
    private ForgeConfigHelper() {}

    public static void register(FMLJavaModLoadingContext context) {
        ModConfigEvent.Loading.getBus(context.getModBusGroup()).addListener(
            (ModConfigEvent.Loading e) -> ForgeConfig.onConfigLoadOrReload(e.getConfig())
        );
        ModConfigEvent.Reloading.getBus(context.getModBusGroup()).addListener(
            (ModConfigEvent.Reloading e) -> ForgeConfig.onConfigLoadOrReload(e.getConfig())
        );
    }
}
