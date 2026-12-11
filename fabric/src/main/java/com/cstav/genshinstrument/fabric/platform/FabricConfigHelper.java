package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.platform.services.IConfigHelper;

import fuzs.forgeconfigapiport.fabric.api.v5.ConfigRegistry;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

public class FabricConfigHelper implements IConfigHelper {

    @Override
    public void register(final ModConfig.Type type, final ModConfigSpec spec) {
        ConfigRegistry.INSTANCE.register(GInstrumentMod.MODID, type, spec);
    }

}
