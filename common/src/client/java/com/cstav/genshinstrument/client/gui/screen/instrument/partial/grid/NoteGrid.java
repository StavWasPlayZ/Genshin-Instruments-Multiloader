package com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid;

import java.util.HashMap;
import java.util.Iterator;
import java.util.function.Consumer;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.IInstrumentLayout;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentNotes;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentResources;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.NoteFactory;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.grid.NoteGridButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior.HeldPlayBehavior;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound.Phase;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.systems.RenderSystem;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.layouts.AbstractLayout;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.GridLayout.RowHelper;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;


/**
 * The {@link NoteButton note} grid of a {@link GridInstrumentScreen}: its notes,
 * their placement, and the clefs and staffs behind them.
 */
@Environment(EnvType.CLIENT)
public class NoteGrid implements IInstrumentLayout, Iterable<NoteGridButton> {
    // Defines which background bar clefs will render for the amount of rows in an instrument.
    private static final String[]
        CLEFS_3 = {"treble", "alto", "bass"},
        CLEFS_2 = {"treble", "bass"}
    ;
    private static final ResourceLocation STAFF_LOCATION = InstrumentResources.getInternalResourceFromGlob(
        "background/staff.png"
    );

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
     * The bounds of the grid, as last arranged
     */
    protected AbstractLayout layout;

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
                        // because the lowest pitch should be at the bottom and not vice versa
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
    

    @Override
    public int arrange(final InstrumentScreen screen) {
        final GridLayout grid = new GridLayout();
        grid.defaultCellSetting().padding(getPaddingHorz(), getPaddingVert());

        final RowHelper rowHelper = grid.createRowHelper(rows);
        forEach(rowHelper::addChild);

        grid.arrangeElements();
        FrameLayout.alignInRectangle(grid, 0, 0, screen.width, screen.height, 0.5f, getVertAlignment());
        grid.arrangeElements();

        layout = grid;
        return grid.getY() - 15;
    }

    /**
     * @return A percentage determining the vertical offset of the grid
     */
    protected float getVertAlignment() {
        return .9f;
    }

    public AbstractLayout getLayout() {
        return layout;
    }


    /**
     * Renders a clef and a staff for every column
     */
    @Override
    public void renderBackground(final InstrumentScreen screen, final GuiGraphics gui) {
        final int clefX = layout.getX() - screen.getNoteSize() + 8;

        for (int i = 0; i < columns; i++) {
            final ResourceLocation clef = getClef(i);
            if (clef != null) {
                renderClef(gui, i, clefX, clef);
            }
        }

        for (int i = 0; i < columns; i++) {
            renderStaff(gui, i);
        }
    }

    /**
     * @return The clef of the given column, from the top. Null for none.
     */
    protected @Nullable ResourceLocation getClef(final int index) {
        final String[] clefs = switch (columns) {
            case 3 -> CLEFS_3;
            case 2 -> CLEFS_2;
            default -> null;
        };

        return (clefs == null) ? null : getClefLocation(clefs[index]);
    }
    /**
     * @return A built-in clef texture, such as {@code treble}
     */
    public static ResourceLocation getClefLocation(final String clefName) {
        return InstrumentResources.getInternalResourceFromGlob("background/clef/" + clefName + ".png");
    }

    protected void renderClef(final GuiGraphics gui, final int index, final int x, final ResourceLocation clef) {
        RenderSystem.enableBlend();

        gui.blit(clef,
            x, layout.getY() + getPaddingVert() + getLayerAddition(index) - 5,
            0, 0,

            GridInstrumentScreen.CLEF_WIDTH, GridInstrumentScreen.CLEF_HEIGHT,
            GridInstrumentScreen.CLEF_WIDTH, GridInstrumentScreen.CLEF_HEIGHT
        );

        RenderSystem.disableBlend();
    }
    protected void renderStaff(final GuiGraphics gui, final int index) {
        final int noteSize = instrumentScreen.getNoteSize();
        RenderSystem.enableBlend();

        gui.blit(STAFF_LOCATION,
            layout.getX() + 2, layout.getY() + getPaddingVert() + getLayerAddition(index),
            0, 0,

            layout.getWidth() - 5, noteSize,
            layout.getWidth() - 5, noteSize
        );

        RenderSystem.disableBlend();
    }

    /**
     * Used for background rendering while determining how deep to go down
     */
    protected int getLayerAddition(final int index) {
        return index * (instrumentScreen.getNoteSize() + getPaddingVert()*2);
    }


    public NoteButton getNoteButton(final int row, final int column) throws IndexOutOfBoundsException {
        // Makes sure the notes were added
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
    public interface SSTIPitchProvider {
        int get(final int row, final int column);
    }

    @Override
    public @NotNull Iterator<NoteGridButton> iterator() {
        // Makes sure the notes were added
        instrumentScreen.notes();

        // This is a basic 2x2 matrix iterator
        return new Iterator<>() {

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


    //#region Deprecated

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

    //#endregion
}
