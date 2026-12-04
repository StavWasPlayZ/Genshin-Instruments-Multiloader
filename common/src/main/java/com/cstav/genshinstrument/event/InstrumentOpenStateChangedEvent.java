package com.cstav.genshinstrument.event;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;

/**
 * An event when the open state of an instrument screen has changed.
 */
@FunctionalInterface
public interface InstrumentOpenStateChangedEvent {

    Event<InstrumentOpenStateChangedEvent> EVENT = EventFactory.createLoop();

    void onOpenStateChanged(InstrumentOpenStateChangedEventArgs args);

    /**
     * @param pos  The position of the block instrument
     * @param hand The hand of the item instrument
     */
    record InstrumentOpenStateChangedEventArgs(
            boolean isOpen,
            Player player,
            Optional<BlockPos> pos,
            Optional<InteractionHand> hand
    ) { }

}
