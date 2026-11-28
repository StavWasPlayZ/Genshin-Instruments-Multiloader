package com.cstav.genshinstrument.event;

import com.cstav.genshinstrument.block.partial.InstrumentBlockEntity;

import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import dev.architectury.event.EventResult;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * Fired for every instrument sound, after its sound-specific event
 * ({@link NoteSoundPlayedEvent}, {@link HeldNoteSoundPlayedEvent}) unless that was canceled.
 */
@FunctionalInterface
public interface InstrumentPlayedEvent {

    Event<InstrumentPlayedEvent> EVENT = EventFactory.createEventResult();

    /**
     * @return {@link EventResult#interruptFalse()} to cancel, otherwise {@link EventResult#pass()}
     */
    EventResult onInstrumentPlayed(InstrumentPlayedEventArgs<?> args);

    /**
     * Fires this event after a sound-specific one, unless that one interrupted.
     *
     * @param specificResult the result of the sound-specific event
     */
    static void fireAfter(final EventResult specificResult, final InstrumentPlayedEventArgs<?> args) {
        if (!specificResult.interruptsFurtherEvaluation()) {
            EVENT.invoker().onInstrumentPlayed(args);
        }
    }


    /**
     * @param <T> The sound object type
     */
    class InstrumentPlayedEventArgs<T> {

        private final T sound;
        private final NoteSoundMetadata soundMeta;
        private final Level level;

        /**
         * Information about the entity initiator.
         * Present if there is indeed an entity initiator.
         */
        private final Optional<EntityInfo> entityInfo;
        public boolean isByEntity() {
            return entityInfo.isPresent();
        }
        public boolean isByPlayer() {
            return entityInfo.map((info) -> info.entity instanceof Player).orElse(false);
        }

        /**
         * Constructor for creating a non-entity event
         */
        public InstrumentPlayedEventArgs(Level level, T sound, NoteSoundMetadata soundMeta) {
            this.level = level;
            this.sound = sound;
            this.soundMeta = soundMeta;

            this.entityInfo = Optional.empty();
        }

        /**
         * Constructor for creating a by-entity event
         */
        public InstrumentPlayedEventArgs(Entity initiator, T sound, NoteSoundMetadata soundMeta) {
            this.level = initiator.level();
            this.sound = sound;
            this.soundMeta = soundMeta;

            this.entityInfo = Optional.of(new EntityInfo(initiator));
        }


        public T sound() {
            return sound;
        }
        public NoteSoundMetadata soundMeta() {
            return soundMeta;
        }
        public Level level() {
            return level;
        }
        public Optional<EntityInfo> entityInfo() {
            return entityInfo;
        }

        /**
         * Convenience method to convert the volume of the note
         * into a {@code float} percentage
         */
        public float volume() {
            return soundMeta.volume() / 100f;
        }


        /**
         * An object containing information
         * about the entity who initiated the event
         */
        public class EntityInfo {
            public final Entity entity;

            /**
             * The hand carrying the <b>item</b> instrument.
             * Empty for when not played by an instrument
             * or is not a player.
             */
            public final Optional<InteractionHand> hand;

            protected final InstrumentPlayedEventArgs<T> baseEvent = InstrumentPlayedEventArgs.this;

            public EntityInfo(Entity entity) {
                this.entity = entity;

                if (
                    (entity instanceof Player player)
                    && (InstrumentEntityData.isItem(player))
                ) {
                    hand = Optional.of(InstrumentEntityData.getHand(player));
                } else {
                    hand = Optional.empty();
                }
            }

            /**
             * <p>Returns whether this event was fired by an item instrument.</p>
             * A {@code false} result does NOT indicate a block instrument.
             * @see EntityInfo#isBlockInstrument
             */
            public boolean isItemInstrument() {
                return hand.isPresent();
            }
            /**
             * <p>Returns whether this event was fired by a block instrument.</p>
             * A {@code false} result does NOT indicate an instrument item.
             * @see EntityInfo#isItemInstrument()
             */
            public boolean isBlockInstrument() {
                return !isItemInstrument()
                    && level.getBlockEntity(baseEvent.soundMeta.pos())
                    instanceof InstrumentBlockEntity;
            }

            /**
             * @return Whether the played sound was not produced by an instrument
             */
            public boolean isNotInstrument() {
                return !isBlockInstrument() && !isItemInstrument();
            }
        }
    }

}
