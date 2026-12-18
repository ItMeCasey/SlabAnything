package com.itmecasey.slabanything.neoforge;

import com.itmecasey.slabanything.common.ModObjects;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.loading.FMLPaths;

@Mod(ModObjects.MOD_ID)
public final class SlabAnythingNeoForge {
    public SlabAnythingNeoForge(IEventBus modBus, ModContainer container) {
        NeoForgeConfig.prepareMigration(FMLPaths.CONFIGDIR.get());
        NeoForgeHooks.registerConfig(container, NeoForgeConfig.SPEC);
        modBus.addListener((ModConfigEvent.Loading e) -> NeoForgeConfig.onConfigLoadOrReload(e.getConfig()));
        modBus.addListener((ModConfigEvent.Reloading e) -> NeoForgeConfig.onConfigLoadOrReload(e.getConfig()));
        NeoForgeRegistryHelper.register(modBus);
        if (NeoForgeHooks.isClient()) {
            NeoForgeConfigScreen.register(container);
            NeoForgeClientHelper.initClient(modBus);
        }
    }
}
