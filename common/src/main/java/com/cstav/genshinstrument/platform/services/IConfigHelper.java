package com.cstav.genshinstrument.platform.services;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Registers config specs with the loader.
 * <p>
 * The spec types themselves are loader-neutral already: NeoForge provides
 * {@link ModConfigSpec} natively, and Fabric gets it from Forge Config API Port.
 * Only the act of registering differs, so that is all this seam covers. The config
 * type is the loader's own class on each side (FML's on NeoForge, Forge Config API
 * Port's on Fabric), so the seam names the type in its method instead.
 *
 * @author StavWasPlayZ
 */
public interface IConfigHelper {

    /**
     * Registers a client config spec for this mod.
     */
    void registerClient(ModConfigSpec spec);

}
