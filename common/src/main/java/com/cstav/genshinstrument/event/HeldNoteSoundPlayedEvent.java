package com.cstav.genshinstrument.event;

import com.cstav.genshinstrument.event.InstrumentPlayedEvent.InstrumentPlayedEventArgs;
import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.networking.packet.instrument.util.HeldSoundPhase;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.cstav.genshinstrument.sound.held.InitiatorID;
import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import dev.architectury.event.EventResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Fired when a {@link HeldNoteSound} has been produced.
 * Unless canceled, {@link InstrumentPlayedEvent} fires after it.
 */
@FunctionalInterface
public interface HeldNoteSoundPlayedEvent {

    Event<HeldNoteSoundPlayedEvent> EVENT = EventFactory.createEventResult();

    /**
     * @return {@link EventResult#interruptFalse()} to cancel, otherwise {@link EventResult#pass()}
     */
    EventResult onHeldNoteSoundPlayed(HeldNoteSoundPlayedEventArgs args);

    /**
     * Fires this event, then {@link InstrumentPlayedEvent} unless canceled.
     */
    static void fire(final HeldNoteSoundPlayedEventArgs args) {
        InstrumentPlayedEvent.fireAfter(EVENT.invoker().onHeldNoteSoundPlayed(args), args);
    }

    class HeldNoteSoundPlayedEventArgs extends InstrumentPlayedEventArgs<HeldNoteSound> {
        public final HeldSoundPhase phase;
        /**
         * The ID of the sound initiator.
         * Can be used to access held sound instances from
         * {@code HeldNoteSounds}.
         */
        public final InitiatorID initiatorID;

        public HeldNoteSoundPlayedEventArgs(Level level, HeldNoteSound sound, NoteSoundMetadata soundMeta,
                                            HeldSoundPhase phase, InitiatorID initiatorID) {
            super(level, sound, soundMeta);
            this.phase = phase;
            this.initiatorID = initiatorID;
        }
        public HeldNoteSoundPlayedEventArgs(Entity initiator, HeldNoteSound sound, NoteSoundMetadata soundMeta,
                                            HeldSoundPhase phase, InitiatorID initiatorID) {
            super(initiator, sound, soundMeta);
            this.phase = phase;
            this.initiatorID = initiatorID;
        }
    }
}
