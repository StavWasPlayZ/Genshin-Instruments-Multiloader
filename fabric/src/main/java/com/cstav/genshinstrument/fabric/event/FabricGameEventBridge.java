package com.cstav.genshinstrument.fabric.event;

import com.cstav.genshinstrument.event.ServerEvents;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

/**
 * Routes Fabric's lifecycle events into common's handlers. Plumbing only - the
 * behavior lives in {@link ServerEvents}.
 */
public class FabricGameEventBridge {

    public static void register() {
        ServerTickEvents.START_WORLD_TICK.register(ServerEvents::onServerTick);
        ServerPlayConnectionEvents.DISCONNECT.register(
            (handler, server) -> ServerEvents.onPlayerLeave(handler.player)
        );
        ServerEntityEvents.ENTITY_LOAD.register(
            (entity, world) -> ServerEvents.onEntityLoad(entity)
        );
    }

}
