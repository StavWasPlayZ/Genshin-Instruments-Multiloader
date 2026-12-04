package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior.HeldPlayBehavior;
import com.cstav.genshinstrument.event.HeldNoteSoundPlayedEvent.HeldNoteSoundPlayedEventArgs;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent.InstrumentPlayedEventArgs;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSoundInstance;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * @deprecated Every {@link InstrumentScreen} handles held notes; a note is held when it has a {@link HeldPlayBehavior}.
 * Use {@link InstrumentScreen#heldNotes()}, {@link InstrumentScreen#sharedScreen()}
 * and {@link InstrumentNotes#setHeldSounds}.
 */
@Deprecated
@Environment(EnvType.CLIENT)
public interface IHeldInstrumentScreen {
    HeldNoteSound[] getHeldNoteSounds();
    void setHeldNoteSounds(final HeldNoteSound[] heldNoteSounds);

    default InstrumentScreen asScreen() {
        return (InstrumentScreen) this;
    }

    default void foreignPlayHeld(final InstrumentPlayedEventArgs<?> event) {
        asScreen().sharedScreen().play(event);
    }

    default void releaseForeign(final HeldNoteSoundPlayedEventArgs event) {
        asScreen().sharedScreen().release(event);
    }
    default void releaseForeign(final HeldNoteSoundInstance sound) {
        asScreen().heldNotes().releaseForeign(sound);
    }

    default void closeHeldScreen() {
        asScreen().heldNotes().releaseAll();
    }
}
