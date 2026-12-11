package com.itmecasey.slabanything.forge;

import com.itmecasey.slabanything.common.ModObjects;
import com.itmecasey.slabanything.common.SlabEligibilityCache;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(ModObjects.MOD_ID)
public final class SlabAnythingForge {
    public SlabAnythingForge(FMLJavaModLoadingContext context) {
        SlabEligibilityCache.init(FMLPaths.CONFIGDIR.get().resolve("slabanything.json"));
        ForgeRegistryHelper.register(context);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ForgeClientHelper.initClient(context);
        }
    }
}
