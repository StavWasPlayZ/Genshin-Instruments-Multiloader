package com.cstav.genshinstrument.fabric;

import com.cstav.genshinstrument.GInstrumentMod;

import net.fabricmc.api.ModInitializer;

/**
 * Fabric entrypoint. Starts common - no mod logic of its own.
 */
public class GenshinInstrumentFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        GInstrumentMod.init();
    }

}
