package com.cstav.genshinstrument.forge.platform;

import com.cstav.genshinstrument.platform.registry.RegistrationProvider;
import com.cstav.genshinstrument.platform.services.IRegistryHelper;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public class ForgeRegistryHelper implements IRegistryHelper {

    /**
     * Every DeferredRegister handed out, so that the entrypoint can attach them all
     * to the mod event bus in one go. Common code has no notion of an event bus, so
     * it cannot do this itself.
     */
    private static final List<DeferredRegister<?>> PROVIDERS = new ArrayList<>();

    /**
     * Attaches every provider created so far to the mod event bus.
     * <p>
     * Must be called <i>after</i> common's initialisation, since that is what
     * class-loads the registry holders and therefore creates the providers.
     * Anything registered afterwards would never be filled.
     */
    public static void attachAll(final IEventBus modEventBus) {
        PROVIDERS.forEach((provider) -> provider.register(modEventBus));
    }

    @Override
    public <T> RegistrationProvider<T> provider(final ResourceKey<? extends Registry<T>> registry, final String modId) {
        final DeferredRegister<T> deferred = DeferredRegister.create(registry, modId);
        PROVIDERS.add(deferred);

        return new ForgeRegistrationProvider<>(deferred);
    }


    private record ForgeRegistrationProvider<T>(DeferredRegister<T> deferred) implements RegistrationProvider<T> {

        @Override
        public <I extends T> Supplier<I> register(final String id, final Supplier<? extends I> factory) {
            // RegistryObject is already a Supplier, and is only filled once Forge
            // fires the registry event.
            return deferred.register(id, factory);
        }

    }

}
