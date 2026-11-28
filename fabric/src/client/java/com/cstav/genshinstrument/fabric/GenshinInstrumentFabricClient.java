package com.cstav.genshinstrument.fabric;

import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.fabric.client.NightwindHornModels;
import com.cstav.genshinstrument.fabric.event.FabricClientGameEventBridge;
import com.cstav.genshinstrument.fabric.platform.FabricClientNetworking;
import com.cstav.genshinstrument.fabric.platform.FabricNetworkHelper;

import net.fabricmc.api.ClientModInitializer;

/**
 * Fabric client entrypoint.
 */
public class GenshinInstrumentFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        FabricNetworkHelper.installClient(new FabricClientNetworking());
        ClientInitiator.initClient();
        FabricClientGameEventBridge.register();
        NightwindHornModels.register();
    }

}
