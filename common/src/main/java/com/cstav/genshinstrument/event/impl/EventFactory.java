package com.cstav.genshinstrument.event.impl;

import java.util.function.Function;

/**
 * Creates {@link Event}s.
 * <p>
 * Mirrors the Fabric API entry point the mod previously used, so the declaration
 * sites in this package read exactly as they did before.
 *
 * @author StavWasPlayZ
 */
public final class EventFactory {

    private EventFactory() {}

    /**
     * Creates an event backed by an array of listeners.
     *
     * @param type           the listener interface, needed to allocate the backing array
     * @param invokerFactory builds an invoker that dispatches to the given listeners
     */
    public static <T> Event<T> createArrayBacked(final Class<? super T> type, final Function<T[], T> invokerFactory) {
        return new Event<>(type, invokerFactory);
    }

}
