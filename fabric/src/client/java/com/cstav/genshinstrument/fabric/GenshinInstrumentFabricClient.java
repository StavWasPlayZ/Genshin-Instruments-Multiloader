package com.cstav.genshinstrument.fabric;

import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.fabric.client.NightwindHornModels;

import net.fabricmc.api.ClientModInitializer;

/**
 * Fabric client entrypoint.
 */
public class GenshinInstrumentFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientInitiator.initClient();
        NightwindHornModels.register();
    }

}
