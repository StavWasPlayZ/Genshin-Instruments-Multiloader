package com.cstav.genshinstrument.platform;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.platform.services.IClientHelper;
import com.cstav.genshinstrument.platform.services.IConfigHelper;
import com.cstav.genshinstrument.platform.services.ICreativeTabHelper;
import com.cstav.genshinstrument.platform.services.IEntityDataHelper;
import com.cstav.genshinstrument.platform.services.INetworkHelper;
import com.cstav.genshinstrument.platform.services.IPlatformHelper;
import com.cstav.genshinstrument.platform.services.IRegistryHelper;

import java.util.ServiceLoader;
import java.util.function.Supplier;

/**
 * The single chokepoint through which all platform-specific behavior is reached.
 * <p>
 * Every platform capability is an accessor on this class, so that call sites read as
 * {@code Services.platform().isModLoaded(...)} and never touch {@link ServiceLoader}
 * themselves. Implementations live in the loader modules under
 * {@code com.cstav.genshinstrument.fabric} / {@code .forge} and are bound through
 * {@code META-INF/services}.
 * <p>
 * Services resolve <i>lazily</i>, on first use. This matters for the client-only
 * services: on Fabric their implementations live in the client source set, so a
 * dedicated server has no provider for them at all. Resolving eagerly would fail
 * the server on services it was never going to call.
 *
 * @author StavWasPlayZ
 */
public class Services {

    private static final Supplier<IPlatformHelper> PLATFORM = lazy(IPlatformHelper.class);
    private static final Supplier<IRegistryHelper> REGISTRY = lazy(IRegistryHelper.class);
    private static final Supplier<IConfigHelper> CONFIG = lazy(IConfigHelper.class);
    private static final Supplier<INetworkHelper> NETWORK = lazy(INetworkHelper.class);
    private static final Supplier<IClientHelper> CLIENT = lazy(IClientHelper.class);
    private static final Supplier<IEntityDataHelper> ENTITY_DATA = lazy(IEntityDataHelper.class);
    private static final Supplier<ICreativeTabHelper> CREATIVE_TAB = lazy(ICreativeTabHelper.class);

    public static IPlatformHelper platform() {
        return PLATFORM.get();
    }
    public static IRegistryHelper registry() {
        return REGISTRY.get();
    }
    public static IConfigHelper config() {
        return CONFIG.get();
    }
    public static INetworkHelper network() {
        return NETWORK.get();
    }
    /**
     * Client-only. Never call this from code a dedicated server reaches.
     */
    public static IClientHelper client() {
        return CLIENT.get();
    }
    public static IEntityDataHelper entityData() {
        return ENTITY_DATA.get();
    }
    public static ICreativeTabHelper creativeTab() {
        return CREATIVE_TAB.get();
    }


    /**
     * Wraps {@link #load} in a supplier that resolves once, on first call.
     */
    private static <T> Supplier<T> lazy(final Class<T> clazz) {
        return new Supplier<>() {
            private T instance;

            @Override
            public synchronized T get() {
                if (instance == null)
                    instance = load(clazz);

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
