package com.cstav.genshinstrument.fabric;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.fabric.event.FabricGameEventBridge;

import net.fabricmc.api.ModInitializer;

/**
 * Fabric entrypoint. Starts common and wires Fabric's lifecycle events to it -
 * no mod logic of its own.
 */
public class GenshinInstrumentFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        GInstrumentMod.init();
        FabricGameEventBridge.register();
    }

}
