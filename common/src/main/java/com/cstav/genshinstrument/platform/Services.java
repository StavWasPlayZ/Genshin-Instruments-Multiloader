package com.cstav.genshinstrument.platform;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.platform.services.IConfigHelper;
import com.cstav.genshinstrument.platform.services.IPlatformHelper;
import com.cstav.genshinstrument.platform.services.IRegistryHelper;

import java.util.ServiceLoader;

/**
 * The single chokepoint through which all platform-specific behavior is reached.
 * <p>
 * Every platform capability is a field on this class, so that call sites read as
 * {@code Services.PLATFORM.isModLoaded(...)} and never touch {@link ServiceLoader}
 * themselves. Implementations live in the loader modules under
 * {@code com.cstav.genshinstrument.fabric} / {@code .forge} and are bound through
 * {@code META-INF/services}.
 *
 * @author StavWasPlayZ
 */
public class Services {

    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);
    public static final IRegistryHelper REGISTRY = load(IRegistryHelper.class);
    public static final IConfigHelper CONFIG = load(IConfigHelper.class);

    /**
     * Loads the loader-provided implementation of the given service interface.
     *
     * @throws IllegalStateException if the running loader ships no implementation,
     *                               which always means a missing {@code META-INF/services} entry
     */
    public static <T> T load(final Class<T> clazz) {
        final T service = ServiceLoader.load(clazz)
            .findFirst()
            .orElseThrow(() -> new IllegalStateException(
                "No implementation of " + clazz.getName() + " was found. " +
                "Every platform service needs a META-INF/services entry in each loader module."
            ));

        GInstrumentMod.LOGGER.debug("Loaded {} for service {}", service.getClass().getName(), clazz.getName());
        return service;
    }

}
