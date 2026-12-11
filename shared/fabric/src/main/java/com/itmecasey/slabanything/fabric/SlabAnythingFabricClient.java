package com.itmecasey.slabanything.fabric;

import net.fabricmc.api.ClientModInitializer;

public final class SlabAnythingFabricClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        FabricClientHelper.initClient();
    }
}
