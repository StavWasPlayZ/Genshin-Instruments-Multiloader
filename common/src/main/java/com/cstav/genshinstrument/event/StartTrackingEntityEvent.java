package com.cstav.genshinstrument.event;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Fired on the server when a player starts tracking an entity -
 * after that player's client was sent the entity's spawn packet.
 * Packets about the entity sent from here are safe to handle on that client.
 */
@FunctionalInterface
public interface StartTrackingEntityEvent {

    Event<StartTrackingEntityEvent> EVENT = EventFactory.createLoop();

    void onStartTracking(StartTrackingEntityEventArgs args);

    /**
     * @param target  The entity now being tracked
     * @param tracker The player now tracking it
     */
    record StartTrackingEntityEventArgs(
            Entity target,
            ServerPlayer tracker
    ) { }

}
