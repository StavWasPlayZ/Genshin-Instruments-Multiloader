package com.cstav.genshinstrument.platform.services;

import com.cstav.genshinstrument.platform.registry.RegistrationProvider;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/**
 * Creates {@link RegistrationProvider}s, the loader-neutral way into Minecraft's registries.
 * <p>
 * Forge cannot write to registries directly - it collects entries and fills them during its
 * own registry event - so common code must never call {@code Registry.register} itself.
 *
 * @author StavWasPlayZ
 */
public interface IRegistryHelper {

    /**
     * Opens a provider for the given registry under the given mod id.
     * <p>
     * On Forge, providers created after the mod event bus has been handed out will
     * never be filled, so create them from static initialisers as usual.
     */
    <T> RegistrationProvider<T> provider(ResourceKey<? extends Registry<T>> registry, String modId);

}
