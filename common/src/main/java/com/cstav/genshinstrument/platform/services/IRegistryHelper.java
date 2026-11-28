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

    <T> RegistrationProvider<T> provider(ResourceKey<? extends Registry<T>> registry, String modId);

}
