package com.cstav.genshinstrument.sound.registrar.impl;

import net.minecraft.resources.Identifier;

public abstract class AbstractNoteSoundRegistrar<T, R extends AbstractNoteSoundRegistrar<T, R>> {
    protected final Identifier baseSoundLocation;

    public AbstractNoteSoundRegistrar(Identifier baseSoundLocation) {
        this.baseSoundLocation = baseSoundLocation;
    }

    public abstract R getThis();
}
