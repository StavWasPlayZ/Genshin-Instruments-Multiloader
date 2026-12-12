package com.cstav.genshinstrument.neoforge.client;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;

/**
 * The key conflict context of keys used inside an instrument screen: active only there,
 * and conflicting only with other keys of this context.
 * <p>
 * Architectury cannot express this, so NeoForge plugin mods set it on their own instrument keys,
 * through {@link KeyMapping#setKeyConflictContext}.
 */
public enum InstrumentKeyConflictContext implements IKeyConflictContext {
    INSTANCE;

    @Override
    public boolean isActive() {
        return Minecraft.getInstance().gui.screen() instanceof InstrumentScreen;
    }

    @Override
    public boolean conflicts(final IKeyConflictContext other) {
        return this == other;
    }
}
