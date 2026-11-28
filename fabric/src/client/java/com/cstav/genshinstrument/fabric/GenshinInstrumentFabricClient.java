package com.cstav.genshinstrument.fabric;

import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.fabric.client.NightwindHornModels;
import com.cstav.genshinstrument.fabric.event.FabricClientGameEventBridge;

import net.fabricmc.api.ClientModInitializer;

/**
 * Fabric client entrypoint.
 */
public class GenshinInstrumentFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientInitiator.initClient();
        FabricClientGameEventBridge.register();
        NightwindHornModels.register();
    }

}
