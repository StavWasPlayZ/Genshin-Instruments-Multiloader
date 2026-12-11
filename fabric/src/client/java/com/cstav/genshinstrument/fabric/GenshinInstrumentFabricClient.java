package com.cstav.genshinstrument.fabric;

import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.client.keyMaps.InstrumentKeyMappings;
import com.cstav.genshinstrument.item.ModItemPredicates;
import com.cstav.genshinstrument.item.ModItemPredicates.InstrumentOpen;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;

/**
 * Fabric client entrypoint.
 */
public class GenshinInstrumentFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientInitiator.initClient();
        KeyMapping.Category.register(InstrumentKeyMappings.CATEGORY.id());
        // Fabric API widens the registry; there is no registration event for item model properties
        ConditionalItemModelProperties.ID_MAPPER.put(ModItemPredicates.INSTRUMENT_OPEN, InstrumentOpen.MAP_CODEC);
    }

}
