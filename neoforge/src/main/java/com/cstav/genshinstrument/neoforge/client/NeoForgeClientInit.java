package com.cstav.genshinstrument.neoforge.client;

import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.client.keyMaps.InstrumentKeyMappings;
import com.cstav.genshinstrument.item.ModItemPredicates;
import com.cstav.genshinstrument.item.ModItemPredicates.InstrumentOpen;
import com.cstav.genshinstrument.neoforge.GenshinInstrumentNeoForge;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

/**
 * NeoForge client init. Runs during mod construction - see {@link GenshinInstrumentNeoForge}.
 */
public final class NeoForgeClientInit {
    private NeoForgeClientInit() {}


    public static void init(final IEventBus modBus) {
        ClientInitiator.initClient();

        InstrumentKeyMappings.TRANSPOSE_UP_MODIFIER.setKeyConflictContext(InstrumentKeyConflictContext.INSTANCE);
        InstrumentKeyMappings.TRANSPOSE_DOWN_MODIFIER.setKeyConflictContext(InstrumentKeyConflictContext.INSTANCE);

        modBus.addListener(NeoForgeClientInit::registerKeyCategory);
        modBus.addListener(NeoForgeClientInit::registerItemModelProperties);
    }

    // Architectury registers the key mappings, but not their category
    private static void registerKeyCategory(final RegisterKeyMappingsEvent event) {
        event.registerCategory(InstrumentKeyMappings.CATEGORY);
    }

    private static void registerItemModelProperties(final RegisterConditionalItemModelPropertyEvent event) {
        event.register(ModItemPredicates.INSTRUMENT_OPEN, InstrumentOpen.MAP_CODEC);
    }

}
