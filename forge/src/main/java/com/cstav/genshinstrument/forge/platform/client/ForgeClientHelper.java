package com.cstav.genshinstrument.forge.platform.client;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.platform.services.IClientHelper;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.settings.IKeyConflictContext;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Forge takes both of these through mod-bus events rather than direct calls, so
 * registrations are queued here and drained by {@link ForgeClientRegistrationBridge}.
 * <p>
 * That makes ordering load-bearing: common's client initialization has to run before
 * those events fire, which is why the entrypoint drives it from mod construction.
 */
@OnlyIn(Dist.CLIENT)
public class ForgeClientHelper implements IClientHelper {

    // Concurrent because Forge constructs mods in parallel, and addons register too.
    static final List<KeyMapping> PENDING_KEYS = new CopyOnWriteArrayList<>();
    static final List<PreparableReloadListener> PENDING_RELOAD_LISTENERS = new CopyOnWriteArrayList<>();

    /**
     * Active only inside an instrument screen, and conflicting only with itself.
     * Same as the previous Forge build's.
     */
    private static final IKeyConflictContext INSTRUMENT_SCREEN_CONTEXT = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            return Minecraft.getInstance().screen instanceof InstrumentScreen;
        }

        @Override
        public boolean conflicts(final IKeyConflictContext other) {
            return this == other;
        }
    };

    /**
     * Set once the corresponding events have fired, so that a late registration
     * complains instead of silently going missing.
     */
    static volatile boolean keysDispatched, reloadListenersDispatched;


    @Override
    public KeyMapping registerKey(final KeyMapping key) {
        if (keysDispatched)
            GInstrumentMod.LOGGER.error(
                "Keybind {} was registered after RegisterKeyMappingsEvent and will not appear",
                key.getName()
            );

        PENDING_KEYS.add(key);
        return key;
    }

    @Override
    public KeyMapping registerInstrumentKey(final KeyMapping key) {
        key.setKeyConflictContext(INSTRUMENT_SCREEN_CONTEXT);
        return registerKey(key);
    }

    @Override
    public void registerReloadListener(final ResourceLocation id, final Consumer<ResourceManager> onReload) {
        if (reloadListenersDispatched)
            GInstrumentMod.LOGGER.error(
                "Reload listener {} was registered after RegisterClientReloadListenersEvent and will not run",
                id
            );

        PENDING_RELOAD_LISTENERS.add(new ResourceManagerReloadListener() {
            @Override
            public void onResourceManagerReload(final @NotNull ResourceManager resourceManager) {
                onReload.accept(resourceManager);
            }

            /**
             * Forge's event cannot name a listener, but the listener can name itself.
             * Left to its default, {@link PreparableReloadListener#getName()} reports
             * the implementing class's simple name - empty for an anonymous class,
             * a synthetic for a lambda - and that is what the reload profiler and the
             * "Finished reloading ..." log line show. This is Fabric's getFabricId.
             */
            @Override
            public @NotNull String getName() {
                return id.toString();
            }
        });
    }

}
