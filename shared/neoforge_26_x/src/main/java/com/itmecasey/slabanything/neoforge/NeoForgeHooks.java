package com.itmecasey.slabanything.neoforge;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class NeoForgeHooks {
    private NeoForgeHooks() {}

    public static boolean isClient() {
        return FMLEnvironment.getDist() == Dist.CLIENT;
    }

    public static void registerConfig(ModContainer container, ModConfigSpec spec) {
        ModConfig.Type type;
        try {
            type = ModConfig.Type.valueOf("LOCAL");
        } catch (IllegalArgumentException e) {
            type = ModConfig.Type.valueOf("COMMON");
        }
        container.registerConfig(type, spec, "slabanything-common.toml");
    }
}
