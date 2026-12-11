package com.itmecasey.slabanything.fabric;

import com.itmecasey.slabanything.common.SlabEligibilityCache;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public final class SlabAnythingFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SlabEligibilityCache.init(FabricLoader.getInstance().getConfigDir().resolve("slabanything.json"));
        FabricRegistryHelper.register();
    }
}
