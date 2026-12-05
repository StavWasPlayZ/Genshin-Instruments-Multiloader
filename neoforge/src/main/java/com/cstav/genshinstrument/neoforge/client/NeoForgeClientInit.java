package com.cstav.genshinstrument.neoforge.client;

import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.client.keyMaps.InstrumentKeyMappings;
import com.cstav.genshinstrument.neoforge.GenshinInstrumentNeoForge;

/**
 * NeoForge client init. Runs during mod construction - see {@link GenshinInstrumentNeoForge}.
 */
public final class NeoForgeClientInit {
    private NeoForgeClientInit() {}


    public static void init() {
        ClientInitiator.initClient();

        InstrumentKeyMappings.TRANSPOSE_UP_MODIFIER.setKeyConflictContext(InstrumentKeyConflictContext.INSTANCE);
        InstrumentKeyMappings.TRANSPOSE_DOWN_MODIFIER.setKeyConflictContext(InstrumentKeyConflictContext.INSTANCE);
    }

}
