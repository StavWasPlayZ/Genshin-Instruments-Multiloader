package com.cstav.genshinstrument.forge.platform;

import com.cstav.genshinstrument.platform.services.IConfigHelper;

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;

public class ForgeConfigHelper implements IConfigHelper {

    @Override
    public void register(final ModConfig.Type type, final ForgeConfigSpec spec) {
        // Resolves against the mod container that is currently loading, so this
        // must be reached from our own initialization.
        ModLoadingContext.get().registerConfig(type, spec);
    }

}
