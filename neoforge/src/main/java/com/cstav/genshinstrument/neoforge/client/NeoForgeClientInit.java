package com.cstav.genshinstrument.forge.client;

import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.client.keyMaps.InstrumentKeyMappings;
import com.cstav.genshinstrument.forge.GenshinInstrumentForge;

/**
 * Forge client init. Runs during mod construction - see {@link GenshinInstrumentForge}.
 */
public class ForgeClientInit {

    public static void init() {
        ClientInitiator.initClient();

        InstrumentKeyMappings.TRANSPOSE_UP_MODIFIER.setKeyConflictContext(InstrumentKeyConflictContext.INSTANCE);
        InstrumentKeyMappings.TRANSPOSE_DOWN_MODIFIER.setKeyConflictContext(InstrumentKeyConflictContext.INSTANCE);
    }

}
