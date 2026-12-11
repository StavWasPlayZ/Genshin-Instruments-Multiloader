package com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid;

import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.NoteFactory;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.Transposition;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.grid.NoteGridButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.label.NoteLabelSupplier;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.GridInstrumentOptionsScreen;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.InstrumentOptionsScreen;
import com.cstav.genshinstrument.client.midi.InstrumentMidiReceiver;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteGridButtonIdentifier;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.registrar.NoteSoundRegistrar;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;


@Environment(EnvType.CLIENT)
public abstract class GridInstrumentScreen extends InstrumentScreen {
    public static final String[] NOTE_LAYOUT = {"C", "D", "E", "F", "G", "A", "B"};

    public static final int DEF_ROWS = NoteSoundRegistrar.DEF_ROWS, DEF_COLUMNS = NoteSoundRegistrar.DEF_COLUMNS,
        CLEF_WIDTH = 26, CLEF_HEIGHT = 52;


    /**
     * @param instrumentId The ID of this instrument
     */
    protected GridInstrumentScreen(final ResourceLocation instrumentId) {
        super(instrumentId);
    }


    public int columns() {
        return DEF_COLUMNS;
    }
    public int rows() {
        return DEF_ROWS;
    }

    /**
     * Fills the note grid with the {@link #getInitSounds() initial sounds}.
     * Override to use {@link NoteFactory#grid} or {@link NoteFactory#heldGrid} directly.
     */
    @Override
    protected void addNotes(final NoteFactory notes) {
        notes.grid(getInitSounds());
    }


    /**
     * <p>
     * An SSTI instrument is a Singular Sound-Type Instrument, such that
     * only the <b>first</b> sound given to {@link NoteFactory#grid} will get used.
     * </p><p>
     * Notes will start with the {@link NoteSound#MIN_PITCH set minimum pitch},
     * and increment their pitch up by 1 for every new instance.
     * </p>
     * This behaviour can be changed by overriding {@link GridInstrumentScreen#createLayout}.
     */
    public boolean isSSTI() {
        return false;
    }

    /**
     * SSTI notes carry their own pitch, so their pitch is fixed
     */
    @Override
    protected Transposition createTransposition() {
        return isSSTI() ? Transposition.fixed() : super.createTransposition();
    }


    /**
     * Creates a note for a singular sound type (SSTI) instrument
     */
    public NoteGridButton createNote(int row, int column, int pitch) {
        return new NoteGridButton(row, column, this, pitch);
    }
    public NoteGridButton createNote(int row, int column) {
        return new NoteGridButton(row, column, this);
    }

    /**
     * @return The preferred label supplier specified in this mod's configs
     */
    public static NoteLabelSupplier getInitLabelSupplier() {
        return ModClientConfigs.GRID_LABEL_TYPE.get().getLabelSupplier();
    }

    

    /**
     * Creates the note grid of this instrument.
     * An SSTI instrument's notes start from the {@link NoteSound#MIN_PITCH minimum pitch}.
     */
    @Override
    protected NoteGrid createLayout() {
        return isSSTI()
            ? new NoteGrid(this, NoteSound.MIN_PITCH)
            : new NoteGrid(this);
    }
    @Override
    public NoteGrid layout() {
        return (NoteGrid) super.layout();
    }

    public final NoteGrid noteGrid = layout();

    @Override
    protected InstrumentOptionsScreen createOptionsScreen() {
        return new GridInstrumentOptionsScreen(this);
    }

    @Override
    public String[] noteLayout() {
        return NOTE_LAYOUT;
    }


    @Override
    protected InstrumentMidiReceiver createMidiReceiver() {
        return ((rows() != 7) || isSSTI()) ? null : new GridInstrumentMidiReceiver(this);
    }
    


    //#region Deprecated

    /**
     * @deprecated Pass the instrument ID to {@link #GridInstrumentScreen(ResourceLocation)}
     * instead of overriding {@link #getInstrumentId()}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    @SuppressWarnings("removal")
    public GridInstrumentScreen() {}

    /**
     * @deprecated Override {@link #addNotes(NoteFactory)} and pass the sounds to {@link NoteFactory#grid}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    @SuppressWarnings("DeprecatedIsStillUsed")
    public NoteSound[] getInitSounds() {
        throw new IllegalStateException(getClass().getName() + " must override addNotes");
    }

    /**
     * @deprecated Use {@link NoteGrid#setNoteSounds(NoteSound[])} of {@link #noteGrid}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    @Override
    @SuppressWarnings("removal")
    public void setNoteSounds(NoteSound[] sounds) {
        noteGrid.setNoteSounds(sounds);
    }

    /**
     * @deprecated Use {@link NoteGrid#getNoteButton(int, int)} of {@link #noteGrid}
     * with the {@link NoteGrid#getFlippedColumn(int) flipped} column.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public NoteButton getNoteButton(final NoteGridButtonIdentifier noteIdentifier) throws IndexOutOfBoundsException {
        return noteGrid.getNoteButton(noteIdentifier.row, noteGrid.getFlippedColumn(noteIdentifier.column));
    }

    /**
     * @deprecated Use {@link NoteGrid#getNoteButton(int, int)} of {@link #noteGrid}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public NoteButton getNoteButton(final int row, final int column) throws IndexOutOfBoundsException {
        return noteGrid.getNoteButton(row, column);
    }

    /**
     * @deprecated Use {@link NoteGrid#getNoteButtonByMIDINote(int)} of {@link #noteGrid}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public NoteButton getNoteButtonByMIDINote(final int note) {
        return noteGrid.getNoteButtonByMIDINote(note);
    }

    //#endregion
}
