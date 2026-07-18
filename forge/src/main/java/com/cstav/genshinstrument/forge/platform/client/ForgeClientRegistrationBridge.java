package com.cstav.genshinstrument.forge.platform.client;

import com.cstav.genshinstrument.GInstrumentMod;

import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Drains what {@link ForgeClientHelper} queued into Forge's registration events.
 * Pure plumbing - no mod logic belongs here.
 */
@Mod.EventBusSubscriber(
    modid = GInstrumentMod.MODID,
    bus = Mod.EventBusSubscriber.Bus.MOD,
    value = Dist.CLIENT
)
public class ForgeClientRegistrationBridge {

    @SubscribeEvent
    public static void onRegisterKeyMappings(final RegisterKeyMappingsEvent event) {
        ForgeClientHelper.PENDING_KEYS.forEach(event::register);
        ForgeClientHelper.keysDispatched = true;
    }

    @SubscribeEvent
    public static void onRegisterReloadListeners(final RegisterClientReloadListenersEvent event) {
        ForgeClientHelper.PENDING_RELOAD_LISTENERS.forEach((listener) ->
            event.registerReloadListener(
                (ResourceManagerReloadListener) listener.onReload()::accept
            )
        );
        ForgeClientHelper.reloadListenersDispatched = true;
    }

}
