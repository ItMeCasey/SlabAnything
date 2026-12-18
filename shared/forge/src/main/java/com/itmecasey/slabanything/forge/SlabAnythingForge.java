package com.itmecasey.slabanything.forge;

import com.itmecasey.slabanything.common.ModObjects;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(ModObjects.MOD_ID)
public final class SlabAnythingForge {
    public SlabAnythingForge(FMLJavaModLoadingContext context) {
        ForgeConfig.prepareMigration(FMLPaths.CONFIGDIR.get());
        context.registerConfig(ModConfig.Type.COMMON, ForgeConfig.SPEC);
        ForgeConfigHelper.register(context);
        ForgeRegistryHelper.register(context);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientHelper.initClient(context);
        }
    }
}
