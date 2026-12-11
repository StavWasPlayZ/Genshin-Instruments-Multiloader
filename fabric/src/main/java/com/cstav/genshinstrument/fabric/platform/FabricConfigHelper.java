package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.platform.services.IConfigHelper;

import fuzs.forgeconfigapiport.fabric.api.v6.ConfigRegistry;
import fuzs.forgeconfigapiport.fabric.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

public class FabricConfigHelper implements IConfigHelper {

    @Override
    public void registerClient(final ModConfigSpec spec) {
        ConfigRegistry.INSTANCE.register(GInstrumentMod.MODID, ModConfig.Type.CLIENT, spec);
    }

}
