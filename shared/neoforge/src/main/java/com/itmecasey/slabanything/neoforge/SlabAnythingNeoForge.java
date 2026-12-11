package com.itmecasey.slabanything.neoforge;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

@Mod(ModObjects.MOD_ID)
public final class SlabAnythingNeoForge {
    public SlabAnythingNeoForge(IEventBus modBus) {
        SlabEligibilityCache.init(FMLPaths.CONFIGDIR.get().resolve("slabanything.json"));
        NeoForgeRegistryHelper.register(modBus);
        if (NeoForgeHooks.isClient()) {
            NeoForgeClientHelper.initClient(modBus);
        }
    }
}
