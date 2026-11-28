package com.cstav.genshinstrument.platform.services;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.function.Consumer;

/**
 * Client-only platform capabilities.
 * <p>
 * Never reach for this from common code that a dedicated server runs - on Fabric
 * the implementation lives in the client source set, so a server has no provider
 * for it at all.
 *
 * @author StavWasPlayZ
 */
@Environment(EnvType.CLIENT)
public interface IClientHelper {

    /**
     * Registers a keybind, so that it appears in the controls screen and
     * participates in conflict checking.
     *
     * @return the same mapping, for convenient field assignment
     */
    KeyMapping registerKey(KeyMapping key);

    /**
     * Registers a keybind that is only read while an {@link InstrumentScreen} is open.
     *
     * @return the same mapping, for convenient field assignment
     */
    default KeyMapping registerInstrumentKey(final KeyMapping key) {
        return registerKey(key);
    }

    /**
     * Registers a listener to run whenever client resources reload.
     *
     * @param id       identifies this listener to the loader
     * @param onReload receives the reloaded resource manager
     */
    void registerReloadListener(ResourceLocation id, Consumer<ResourceManager> onReload);

}
