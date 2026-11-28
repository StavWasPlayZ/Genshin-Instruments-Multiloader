package com.cstav.genshinstrument.forge.platform;

import com.cstav.genshinstrument.platform.registry.RegistrationProvider;
import com.cstav.genshinstrument.platform.services.IRegistryHelper;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLModContainer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

public class ForgeRegistryHelper implements IRegistryHelper {

    /**
     * Every DeferredRegister handed out, for {@link #verifyAll}.
     * Concurrent because Forge constructs mods in parallel, and addons create providers too.
     */
    private static final List<DeferredRegister<?>> PROVIDERS = new CopyOnWriteArrayList<>();

    /**
     * Throws if any entry handed out was never filled - a provider that was created
     * too late, or never reached Forge's registry event.
     * Listens to {@link FMLCommonSetupEvent}, which runs after all registry events.
     */
    public static void verifyAll() {
        final List<ResourceLocation> missing = PROVIDERS.stream()
            .flatMap((provider) -> provider.getEntries().stream())
            .filter((entry) -> !entry.isPresent())
            .map(RegistryObject::getId)
            .toList();

        if (!missing.isEmpty())
            throw new IllegalStateException("Registry entries were never registered: " + missing);
    }

    /**
     * Attaches the provider to the event bus of the mod being constructed, so that
     * addons' providers land on their own bus.
     *
     * @throws IllegalStateException if no mod is loading on this thread
     */
    @Override
    public <T> RegistrationProvider<T> provider(final ResourceKey<? extends Registry<T>> registry, final String modId) {
        final ModContainer container = ModLoadingContext.get().getActiveContainer();
        if (!(container instanceof FMLModContainer fmlContainer))
            throw new IllegalStateException(
                "Registry provider for " + modId + " created outside of mod loading"
            );

        final DeferredRegister<T> deferred = DeferredRegister.create(registry, modId);
        deferred.register(fmlContainer.getEventBus());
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
