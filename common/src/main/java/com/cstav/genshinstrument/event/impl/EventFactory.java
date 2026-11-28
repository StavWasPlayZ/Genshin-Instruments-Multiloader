package com.cstav.genshinstrument.event.impl;

import java.util.function.Function;

/**
 * Creates {@link Event}s.
 */
public final class EventFactory {

    private EventFactory() {}

    public static <T> Event<T> createArrayBacked(final Class<? super T> type, final Function<T[], T> invokerFactory) {
        return new Event<>(type, invokerFactory);
    }

}
