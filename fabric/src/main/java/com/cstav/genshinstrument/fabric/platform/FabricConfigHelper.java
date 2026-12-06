package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.platform.services.IConfigHelper;

import fuzs.forgeconfigapiport.fabric.api.neoforge.v4.NeoForgeConfigRegistry;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

public class FabricConfigHelper implements IConfigHelper {

    @Override
    public void register(final ModConfig.Type type, final ModConfigSpec spec) {
        NeoForgeConfigRegistry.INSTANCE.register(GInstrumentMod.MODID, type, spec);
    }

}
