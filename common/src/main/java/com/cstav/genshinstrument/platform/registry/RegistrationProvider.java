package com.cstav.genshinstrument.platform.registry;

import java.util.function.Supplier;

/**
 * A handle for registering objects into one Minecraft registry, under one mod ID.
 * <p>
 * Obtain one through {@code Services.registry().provider(...)}.
 * <p>
 * Registration is always <i>deferred</i> in shape, even where a loader could do it
 * eagerly: {@link #register} takes a factory and hands back a {@link Supplier}, which
 * is the only contract both loaders can honor. On Forge, the factory is not invoked
 * until Forge fires its registry event, so <b>never</b> assume the object exists at
 * the point you registered it - always go through the returned supplier.
 *
 * @param <T> the registry's element type
 * @author StavWasPlayZ
 */
public interface RegistrationProvider<T> {

    /**
     * Registers an object under {@code <modId>:<id>}.
     *
     * @param id      the path of this object's ResourceLocation
     * @param factory creates the object. On Forge this runs later, during the
     *                registry event; on Fabric it runs immediately.
     * @return a supplier of the registered object, valid once registration has run
     */
    <I extends T> Supplier<I> register(String id, Supplier<? extends I> factory);

}
