package com.cstav.genshinstrument.event.impl;

import java.lang.reflect.Array;
import java.util.Arrays;
import java.util.Objects;
import java.util.function.Function;

/**
 * An event other mods can subscribe to.
 * <p>
 * This replaces Fabric API's {@code Event} with an equivalent that lives in common,
 * so the mod's event API is identical on every loader and owes nothing to either
 * loader's event bus. The semantics are the same as the array-backed Fabric event:
 * listeners are invoked in registration order, through an invoker rebuilt whenever
 * the listener set changes.
 *
 * @param <T> the listener type
 * @author StavWasPlayZ
 */
public class Event<T> {

    private final Class<? super T> type;
    private final Function<T[], T> invokerFactory;

    private T[] listeners;
    private volatile T invoker;

    Event(final Class<? super T> type, final Function<T[], T> invokerFactory) {
        this.type = type;
        this.invokerFactory = invokerFactory;

        this.listeners = newArray(0);
        rebuildInvoker();
    }


    /**
     * Subscribes to this event. Listeners are invoked in registration order.
     */
    public synchronized void register(final T listener) {
        Objects.requireNonNull(listener, "Cannot register a null listener");

        final T[] grown = Arrays.copyOf(listeners, listeners.length + 1);
        grown[listeners.length] = listener;
        listeners = grown;

        rebuildInvoker();
    }

    /**
     * The object to fire this event through. Never null - firing an event with no
     * listeners is a no-op rather than an error.
     */
    public T invoker() {
        return invoker;
    }


    private void rebuildInvoker() {
        invoker = invokerFactory.apply(listeners);
    }

    @SuppressWarnings("unchecked")
    private T[] newArray(final int size) {
        return (T[]) Array.newInstance(type, size);
    }

}
