package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.platform.registry.RegistrationProvider;
import com.cstav.genshinstrument.platform.services.IRegistryHelper;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

public class FabricRegistryHelper implements IRegistryHelper {

    @SuppressWarnings("unchecked")
    @Override
    public <T> RegistrationProvider<T> provider(final ResourceKey<? extends Registry<T>> registry, final String modId) {
        final Registry<T> target = (Registry<T>) BuiltInRegistries.REGISTRY.get(registry.location());

        if (target == null)
            throw new IllegalArgumentException("No such registry: " + registry.location());

        return new FabricRegistrationProvider<>(target, modId);
    }


    private record FabricRegistrationProvider<T>(Registry<T> registry, String modId) implements RegistrationProvider<T> {

        @Override
        public <I extends T> Supplier<I> register(final String id, final Supplier<? extends I> factory) {
            // Fabric registers eagerly, so the supplier is over an object that already exists.
            final I value = Registry.register(registry, new ResourceLocation(modId, id), factory.get());
            return () -> value;
        }

    }

}
