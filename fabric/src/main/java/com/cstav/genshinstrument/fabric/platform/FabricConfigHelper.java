package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.platform.services.IConfigHelper;

import fuzs.forgeconfigapiport.api.config.v2.ForgeConfigRegistry;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.config.ModConfig;

public class FabricConfigHelper implements IConfigHelper {

    @Override
    public void register(final ModConfig.Type type, final ForgeConfigSpec spec) {
        ForgeConfigRegistry.INSTANCE.register(GInstrumentMod.MODID, type, spec);
    }

}
