package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.event.ClientEvents;
import com.cstav.genshinstrument.event.HeldNoteSoundPlayedEvent.HeldNoteSoundPlayedEventArgs;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent.InstrumentPlayedEventArgs;
import com.cstav.genshinstrument.event.NoteSoundPlayedEvent.NoteSoundPlayedEventArgs;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound.Phase;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.Optional;

/**
 * Shows the notes other players play on the same instrument;
 * aka "Shared instrument screen".
 *
 * @see ClientEvents#onInstrumentPlayed
 */
@Environment(EnvType.CLIENT)
public final class SharedScreen {
    private SharedScreen() {}

    /**
     * Shows the note a foreign player played
     */
    public static void play(final InstrumentNotes notes, final InstrumentPlayedEventArgs<?> event) {
        lookupSound(event)
            .flatMap((sound) -> findNote(notes, event, sound))
            .ifPresent((note) -> note.getPlayBehavior().playForeign(note, event));
    }
    /**
     * Shows the note a foreign player released
     */
    public static void release(final InstrumentNotes notes, final HeldNoteSoundPlayedEventArgs event) {
        findNote(notes, event, event.sound().getSound(Phase.ATTACK))
            .ifPresent((note) -> note.getPlayBehavior().releaseForeign(note));
    }

    /**
     * @param sound The sound to look the note up by, if the event has no note identifier
     * @return The note a foreign player played, if this instrument has it
     */
    public static Optional<NoteButton> findNote(final InstrumentNotes notes,
                                                final InstrumentPlayedEventArgs<?> event, final NoteSound sound) {
        try {
            return notes.find(
                event.soundMeta().noteIdentifier(),
                sound, event.soundMeta().pitch()
            );
        } catch (Exception ignore) {
            // An identifier of another instrument may not handle ours
            return Optional.empty();
        }
    }

    /**
     * @return The sound identifying the played note: the sound of a tap, or the attack phase of a held sound
     */
    private static Optional<NoteSound> lookupSound(final InstrumentPlayedEventArgs<?> event) {
        if (event instanceof NoteSoundPlayedEventArgs e)
            return Optional.of(e.sound());
        if (event instanceof HeldNoteSoundPlayedEventArgs e)
            return Optional.of(e.sound().getSound(Phase.ATTACK));

        return Optional.empty();
    }
}
