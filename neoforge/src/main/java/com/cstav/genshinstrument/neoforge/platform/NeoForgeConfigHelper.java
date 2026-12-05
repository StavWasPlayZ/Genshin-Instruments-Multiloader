package com.cstav.genshinstrument.neoforge.platform;

import com.cstav.genshinstrument.platform.services.IConfigHelper;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

public class NeoForgeConfigHelper implements IConfigHelper {

    @Override
    public void register(final ModConfig.Type type, final ModConfigSpec spec) {
        // Resolves against the mod container that is currently loading, so this
        // must be reached from our own initialization.
        ModLoadingContext.get().getActiveContainer().registerConfig(type, spec);
    }

}
