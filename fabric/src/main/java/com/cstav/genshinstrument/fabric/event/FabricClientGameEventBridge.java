package com.cstav.genshinstrument.fabric.event;

import com.cstav.genshinstrument.event.ClientEvents;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;

/**
 * Routes Fabric's client lifecycle events into common's handlers.
 */
@Environment(EnvType.CLIENT)
public class FabricClientGameEventBridge {

    public static void register() {
        ClientTickEvents.START_CLIENT_TICK.register(ClientEvents::onClientTick);
        ServerWorldEvents.UNLOAD.register((server, world) -> ClientEvents.onLevelUnload());
        ClientLifecycleEvents.CLIENT_STOPPING.register((client) -> ClientEvents.onGameShutdown());
    }

}
