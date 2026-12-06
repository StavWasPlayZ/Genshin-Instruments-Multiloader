package com.cstav.genshinstrument.platform;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.platform.services.IConfigHelper;
import com.cstav.genshinstrument.platform.services.ICreativeTabHelper;
import com.cstav.genshinstrument.platform.services.IEntityDataHelper;

import java.util.ServiceLoader;
import java.util.function.Supplier;

/**
 * The single chokepoint for the platform-specific behavior that Architectury API does
 * not cover. Everything else goes through Architectury directly.
 * <p>
 * Every such capability is an accessor on this class, so that call sites read as
 * {@code Services.config().register(...)} and never touch {@link ServiceLoader}
 * themselves. Implementations live in the loader modules under
 * {@code com.cstav.genshinstrument.fabric} / {@code .neoforge} and are bound through
 * {@code META-INF/services}.
 * <p>
 * Services resolve <i>lazily</i>, on first use.
 *
 * @author StavWasPlayZ
 */
public class Services {

    private static final Supplier<IConfigHelper> CONFIG = lazy(IConfigHelper.class);
    private static final Supplier<IEntityDataHelper> ENTITY_DATA = lazy(IEntityDataHelper.class);
    private static final Supplier<ICreativeTabHelper> CREATIVE_TABS = lazy(ICreativeTabHelper.class);

    public static IConfigHelper config() {
        return CONFIG.get();
    }
    public static IEntityDataHelper entityData() {
        return ENTITY_DATA.get();
    }
    public static ICreativeTabHelper creativeTabs() {
        return CREATIVE_TABS.get();
    }


    /**
     * Wraps {@link #load} in a supplier that resolves once, on first call.
     */
    private static <T> Supplier<T> lazy(final Class<T> clazz) {
        return new Supplier<>() {
            private T instance;

            @Override
            public synchronized T get() {
                if (instance == null) {
                    instance = load(clazz);
                }

                return instance;
            }
        };
    }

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
