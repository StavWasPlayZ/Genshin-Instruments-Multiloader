package com.cstav.genshinstrument.event;

import com.cstav.genshinstrument.event.InstrumentPlayedEvent.InstrumentPlayedEventArgs;
import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.sound.NoteSound;
import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import dev.architectury.event.EventResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * An event fired when a {@link NoteSound} has been produced.
 * Unless canceled, {@link InstrumentPlayedEvent} fires after it.
 */
@FunctionalInterface
public interface NoteSoundPlayedEvent {

    Event<NoteSoundPlayedEvent> EVENT = EventFactory.createEventResult();

    /**
     * @return {@link EventResult#interruptFalse()} to cancel, otherwise {@link EventResult#pass()}
     */
    EventResult onNoteSoundPlayed(NoteSoundPlayedEventArgs args);

    /**
     * Fires this event, then {@link InstrumentPlayedEvent} unless canceled.
     */
    static void fire(final NoteSoundPlayedEventArgs args) {
        InstrumentPlayedEvent.fireAfter(EVENT.invoker().onNoteSoundPlayed(args), args);
    }

    class NoteSoundPlayedEventArgs extends InstrumentPlayedEventArgs<NoteSound> {
        public NoteSoundPlayedEventArgs(Level level, NoteSound sound, NoteSoundMetadata soundMeta) {
            super(level, sound, soundMeta);
        }

        public NoteSoundPlayedEventArgs(Entity initiator, NoteSound sound, NoteSoundMetadata soundMeta) {
            super(initiator, sound, soundMeta);
        }
    }
}
