package com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid;

import java.util.HashMap;
import java.util.Iterator;
import java.util.function.Consumer;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentNotes;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.NoteFactory;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.grid.NoteGridButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior.HeldPlayBehavior;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound.Phase;
import com.mojang.blaze3d.platform.InputConstants.Key;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.layouts.AbstractLayout;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.GridLayout.RowHelper;
import org.jetbrains.annotations.NotNull;


/**
 * A class holding an abstract {@link NoteButton note} grid for {@link GridInstrumentScreen}.
 * All fields are described in there.
 */
@Environment(EnvType.CLIENT)
public class NoteGrid implements Iterable<NoteGridButton> {

    public static int getPaddingHorz() {
        return 9;
    }
    public static int getPaddingVert() {
        return 7;
    }

    
    public final GridInstrumentScreen instrumentScreen;
    protected final NoteGridButton[][] notes;
    private final SSTIPitchProvider pitchProvider;
    private NoteSound[] noteSounds;
    private boolean notesAdded = false;

    public final int rows, columns;

    /**
     * The notes are added by {@link NoteFactory#grid} or {@link NoteFactory#heldGrid}
     */
    public NoteGrid(GridInstrumentScreen instrumentScreen, SSTIPitchProvider pitchProvider) {
        this.instrumentScreen = instrumentScreen;
        this.pitchProvider = pitchProvider;

        rows = instrumentScreen.rows();
        columns = instrumentScreen.columns();

        notes = new NoteGridButton[columns][rows];
    }
    public NoteGrid(GridInstrumentScreen instrumentScreen) {
        this(instrumentScreen, null);
    }

    /**
     * Constructs a linearly increasing pitch note grid for an SSTI-type instrument.
     * @param beginningNote The note to start the linear pitch increment.
     * @param noteSkip The amount of pitch to skip over every note in the linear pitch increment.
     */
    public NoteGrid(GridInstrumentScreen instrumentScreen, int beginningNote, int noteSkip) {
        this(instrumentScreen, (row, column) -> beginningNote +
                (noteSkip * (row + column * instrumentScreen.rows()))
        );
    }
    /**
     * Constructs a linearly increasing pitch note grid for an SSTI-type instrument. The increment is set to 1.
     * @param beginningNote The note to start the linear pitch increment.
     */
    public NoteGrid(GridInstrumentScreen instrumentScreen, int beginningNote) {
        this(instrumentScreen, beginningNote, 1);
    }

    /**
     * Fills this grid with tapped notes
     * @param sounds The sounds by grid index. An SSTI instrument only uses the first.
     */
    public void addNotes(final NoteFactory factory, final NoteSound[] sounds) {
        noteSounds = sounds;

        createNotes(factory, (note) -> {
            final int slot = soundSlotOf(note);
            note.setSound(sounds[slot]);
            factory.add(note, note.getKey(), slot);
        });
    }
    /**
     * Fills this grid with held notes
     * @param sounds The sounds by grid index
     */
    public void addHeldNotes(final NoteFactory factory, final HeldNoteSound[] sounds) {
        noteSounds = HeldNoteSound.getSounds(sounds, Phase.ATTACK);

        createNotes(factory, (note) -> {
            final int slot = soundSlotOf(note);
            note.setPlayBehavior(new HeldPlayBehavior(sounds[slot]));
            factory.add(note, note.getKey(), slot);
        });
    }

    private void createNotes(final NoteFactory factory, final Consumer<NoteGridButton> adder) {
        if (notesAdded)
            throw new IllegalStateException("The notes of this grid were already added");
        notesAdded = true;

        factory.notes().setIdentifyByPitch(instrumentScreen.isSSTI());

        for (int i = 0; i < columns; i++) {
            // Columns should start from the bottom/lowest pitch, unlike how an array axis' structure is sorted.
            // Hence, we flip the Y index:
            final int column = getFlippedColumn(i);

            for (int j = 0; j < rows; j++) {
                final NoteGridButton note = instrumentScreen.isSSTI()
                    ? instrumentScreen.createNote(j, column,
                        // Provide the flipped column to the provider
                        // because the lowest pitch should be at the bottom and not vice-versa
                        pitchProvider.get(j, i)
                    )
                    : instrumentScreen.createNote(j, column);

                notes[i][j] = note;
                adder.accept(note);
            }
        }
    }

    /**
     * @return The index of the note's sound: its grid index, or the first sound for SSTI instruments
     */
    private int soundSlotOf(final NoteGridButton note) {
        return instrumentScreen.isSSTI() ? 0 : note.posToIndex();
    }


    /**
     * @return The tap sounds last set to this grid
     */
    public NoteSound[] getNoteSounds() {
        return noteSounds;
    }
    public void setNoteSounds(final NoteSound[] noteSounds) {
        instrumentScreen.notes().setSounds(noteSounds);
        this.noteSounds = noteSounds;
    }
    

    /**
     * Constructs a new grid of notes as described in this object.
     * @param vertAlignment A percentage determining the vertical offset of the grid
     * @param screenWidth The width of the screen
     * @param screenHeight The height of the screen
     * @return A new {@link NoteButton} grid
     */
    public AbstractLayout initNoteGridLayout(final float vertAlignment, final int screenWidth, final int screenHeight) {
        final GridLayout grid = new GridLayout();
        grid.defaultCellSetting().padding(getPaddingHorz(), getPaddingVert());

        final RowHelper rowHelper = grid.createRowHelper(rows);
        forEach(rowHelper::addChild);

        
        grid.arrangeElements();
        FrameLayout.alignInRectangle(grid, 0, 0, screenWidth, screenHeight, 0.5f, vertAlignment);
        grid.arrangeElements();
        
        // Initialize all the notes
        forEach(NoteButton::init);

        return grid;
    }


    /**
     * @deprecated The keys are taken from {@link NoteGridButton#getKey()} into {@link InstrumentNotes#keyMap()}
     */
    @Deprecated
    public HashMap<Key, NoteButton> genKeyboardMap(final Key[][] keyMap) {
        final HashMap<Key, NoteButton> result = new HashMap<>(rows * columns);

        for (int i = 0; i < columns; i++) {
            for (int j = 0; j < rows; j++) {
                result.put(keyMap[i][j], getNoteButton(j, getFlippedColumn(i)));
            }
        }

        return result;
    }


    public NoteButton getNoteButton(final int row, final int column) throws IndexOutOfBoundsException {
        instrumentScreen.notes();
        return notes[column][row];
    }

    /**
     * Retrieves the note button corresponding to the MIDI note {@code note}.
     * Starts from bottom-left corner (0, 0).
     */
    public NoteButton getNoteButtonByMIDINote(final int note) {
        return getNoteButton(note % rows, note / rows);
    }

    /**
     * Maps an array column to a note grid column by flipping it
     * @return The flipped column of {@code column}
     */
    public int getFlippedColumn(final int column) {
        return getFlippedColumn(column, columns);
    }
    /**
     * Maps an array column to a note grid column by flipping it
     * @return The flipped column of {@code column}
     */
    public static int getFlippedColumn(final int column, final int columns) {
        return columns - 1 - column;
    }


    @FunctionalInterface
    public static interface SSTIPitchProvider {
        int get(final int row, final int column);
    }

    @Override
    public @NotNull Iterator<NoteGridButton> iterator() {
        instrumentScreen.notes();

        // This is a basic 2x2 matrix iterator
        return new Iterator<NoteGridButton>() {

            private int i, j;

            @Override
            public boolean hasNext() {
                return i < columns;
            }

            @Override
            public NoteGridButton next() {
                final NoteGridButton btn = notes[getFlippedColumn(i)][j];

                if (j >= (rows - 1)) {
                    j = 0;
                    i++;
                } else {
                    j++;
                }

                return btn;
            }

        };
    }
}
