package com.cstav.genshinstrument.fabric;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.fabric.attachment.OpenStateAttachment;

import net.fabricmc.api.ModInitializer;

/**
 * Fabric entrypoint. Registers the open state attachment and starts common - no mod logic of its own.
 */
public class GenshinInstrumentFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        OpenStateAttachment.register();
        GInstrumentMod.init();
    }

}
