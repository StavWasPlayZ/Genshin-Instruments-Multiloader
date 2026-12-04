package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid.GridInstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior.HeldPlayBehavior;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.mojang.blaze3d.platform.InputConstants.Key;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jetbrains.annotations.Nullable;

/**
 * Adds the notes of an instrument, choosing how each one sounds.
 * Tapped and held notes may be mixed freely.
 *
 * @see InstrumentScreen#addNotes(NoteFactory)
 */
@Environment(EnvType.CLIENT)
public class NoteFactory {
    private final InstrumentScreen screen;
    private final InstrumentNotes notes;

    private int tapSlots = 0, heldSlots = 0;

    public NoteFactory(final InstrumentScreen screen, final InstrumentNotes notes) {
        this.screen = screen;
        this.notes = notes;
    }


    /**
     * Adds a note that plays its sound once per press
     * @param key The key playing the note, or null for none
     */
    public <T extends NoteButton> T tap(final T note, @Nullable final Key key) {
        notes.add(note, key, tapSlots++);
        return note;
    }
    public <T extends NoteButton> T tap(final T note) {
        return tap(note, null);
    }

    /**
     * Adds a note whose sound is held until the note is released
     * @param key The key playing the note, or null for none
     */
    public <T extends NoteButton> T held(final T note, final HeldNoteSound sound, @Nullable final Key key) {
        note.setPlayBehavior(new HeldPlayBehavior(sound));
        notes.add(note, key, heldSlots++);
        return note;
    }
    public <T extends NoteButton> T held(final T note, final HeldNoteSound sound) {
        return held(note, sound, null);
    }

    /**
     * Adds a note with an explicit sound slot.
     * Its play behavior must already be set.
     * @see InstrumentNotes#add
     */
    public <T extends NoteButton> T add(final T note, @Nullable final Key key, final int soundSlot) {
        notes.add(note, key, soundSlot);
        return note;
    }


    /**
     * Fills the note grid of a {@link GridInstrumentScreen} with tapped notes
     * @param sounds The sounds by grid index. An SSTI instrument only uses the first.
     */
    public void grid(final NoteSound[] sounds) {
        gridScreen().noteGrid.addNotes(this, sounds);
    }
    /**
     * Fills the note grid of a {@link GridInstrumentScreen} with held notes
     * @param sounds The sounds by grid index
     */
    public void heldGrid(final HeldNoteSound[] sounds) {
        gridScreen().noteGrid.addHeldNotes(this, sounds);
    }

    public InstrumentNotes notes() {
        return notes;
    }

    private GridInstrumentScreen gridScreen() {
        if (!(screen instanceof GridInstrumentScreen gridScreen))
            throw new IllegalStateException("Only a grid instrument has a note grid");

        return gridScreen;
    }
}
