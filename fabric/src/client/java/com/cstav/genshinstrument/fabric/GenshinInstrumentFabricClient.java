package com.cstav.genshinstrument.fabric;

import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.client.keyMaps.InstrumentKeyMappings;
import com.cstav.genshinstrument.item.ModItemPredicates;
import com.cstav.genshinstrument.item.ModItemPredicates.InstrumentOpen;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.core.Registry;

/**
 * Fabric client entrypoint.
 */
public class GenshinInstrumentFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientInitiator.initClient();
        KeyMapping.Category.register(InstrumentKeyMappings.CATEGORY.id());
        Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, ModItemPredicates.INSTRUMENT_OPEN, InstrumentOpen.MAP_CODEC);
    }

}
