package com.cstav.genshinstrument.platform.services;

import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Registers config specs with the loader.
 * <p>
 * The spec types themselves are loader-neutral already: NeoForge provides
 * {@link ModConfigSpec} natively, and Fabric gets it from Forge Config API Port.
 * Only the act of registering differs, so that is all this seam covers.
 *
 * @author StavWasPlayZ
 */
public interface IConfigHelper {

    /**
     * Registers a config spec for this mod under the given config type.
     */
    void register(ModConfig.Type type, ModConfigSpec spec);

}
