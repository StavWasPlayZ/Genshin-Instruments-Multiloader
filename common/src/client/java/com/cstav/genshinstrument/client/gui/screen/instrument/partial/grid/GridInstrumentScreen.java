package com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid;

import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentResources;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.NoteFactory;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.Transposition;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.grid.NoteGridButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.label.NoteLabelSupplier;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.GridInstrumentOptionsScreen;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.InstrumentOptionsScreen;
import com.cstav.genshinstrument.client.midi.InstrumentMidiReceiver;
import com.cstav.genshinstrument.client.util.ClientUtil;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteGridButtonIdentifier;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.registrar.NoteSoundRegistrar;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.layouts.AbstractLayout;
import net.minecraft.resources.ResourceLocation;

import java.awt.*;

@Environment(EnvType.CLIENT)
public abstract class GridInstrumentScreen extends InstrumentScreen {
    public static final String[] NOTE_LAYOUT = {"C", "D", "E", "F", "G", "A", "B"};

    public static final int DEF_ROWS = NoteSoundRegistrar.DEF_ROWS, DEF_COLUMNS = NoteSoundRegistrar.DEF_COLUMNS,
        CLEF_WIDTH = 26, CLEF_HEIGHT = 52;

    protected AbstractLayout grid;


    /**
     * @param instrumentId The ID of this instrument
     */
    protected GridInstrumentScreen(final ResourceLocation instrumentId) {
        super(instrumentId);
    }
    /**
     * @deprecated Pass the instrument ID to {@link #GridInstrumentScreen(ResourceLocation)}
     * instead of overriding {@link #getInstrumentId()}
     */
    @Deprecated
    public GridInstrumentScreen() {}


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
     * @deprecated Override {@link #addNotes(NoteFactory)} and pass the sounds to {@link NoteFactory#grid}
     */
    @Deprecated
    public NoteSound[] getInitSounds() {
        throw new IllegalStateException(getClass().getName() + " must override addNotes");
    }

    /**
     * @deprecated Use {@link NoteGrid#setNoteSounds(NoteSound[])} of {@link #noteGrid}
     */
    @Deprecated
    @Override
    public void setNoteSounds(NoteSound[] sounds) {
        noteGrid.setNoteSounds(sounds);
    }


    /**
     * <p>
     * An SSTI instrument is a Singular Sound-Type Instrument, such that
     * only the <b>first</b> sound given to {@link NoteFactory#grid} will get used.
     * </p><p>
     * Notes will start with the {@link NoteSound#MIN_PITCH set minimum pitch},
     * and increment their pitch up by 1 for every new instance.
     * </p>
     * This behaviour can be changed by overriding {@link GridInstrumentScreen#initNoteGrid}.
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
     * @deprecated Use {@link NoteGrid#getNoteButton(int, int)} of {@link #noteGrid}
     * with the {@link NoteGrid#getFlippedColumn(int) flipped} column
     */
    @Deprecated
    public NoteButton getNoteButton(final NoteGridButtonIdentifier noteIdentifier) throws IndexOutOfBoundsException {
        return noteGrid.getNoteButton(noteIdentifier.row, noteGrid.getFlippedColumn(noteIdentifier.column));
    }
    /**
     * @deprecated Use {@link NoteGrid#getNoteButton(int, int)} of {@link #noteGrid}
     */
    @Deprecated
    public NoteButton getNoteButton(final int row, final int column) throws IndexOutOfBoundsException {
        return noteGrid.getNoteButton(row, column);
    }
    /**
     * @deprecated Use {@link NoteGrid#getNoteButtonByMIDINote(int)} of {@link #noteGrid}
     */
    @Deprecated
    public NoteButton getNoteButtonByMIDINote(final int note) {
        return noteGrid.getNoteButtonByMIDINote(note);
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
     * Initializes a new Note Grid to be paired with this instrument
     * @return The new Note Grid
     */
    public NoteGrid initNoteGrid() {
        return isSSTI()
            ? new NoteGrid(this, NoteSound.MIN_PITCH)
            : new NoteGrid(this);
    }

    public final NoteGrid noteGrid = initNoteGrid();

    @Override
    protected InstrumentOptionsScreen initInstrumentOptionsScreen() {
        return new GridInstrumentOptionsScreen(this);
    }

    @Override
    public String[] noteLayout() {
        return NOTE_LAYOUT;
    }
    

    @Override
    protected void init() {
        grid = noteGrid.initNoteGridLayout(.9f, width, height);
        grid.visitWidgets(this::addRenderableWidget);
        
        initOptionsButton(grid.getY() - 15);
        super.init();
    }


    @Override
    public void renderInstrument(GuiGraphics gui, int pMouseX, int pMouseY, float pPartialTick) {
        if (ModClientConfigs.RENDER_BACKGROUND.get()) {
            RenderSystem.enableBlend();

            ClientUtil.setShaderColor(Color.WHITE, .6f);
            renderInstrumentBackground(gui);
            ClientUtil.resetShaderColor();

            RenderSystem.disableBlend();
        }
            
        super.renderInstrument(gui, pMouseX, pMouseY, pPartialTick);
    }


    /**
     * Renders the background of this grid instrument.
     * This render method will only work for a 3-column instrument. Overwrite it
     * to customize the background.
     */
    protected void renderInstrumentBackground(final GuiGraphics gui) {
        final int clefX = grid.getX() - getNoteSize() + 8;

        // Implement your own otherwise, idk
        if (columns() == 3) {
            renderClef(gui, 0, clefX, "treble");
            renderClef(gui, 1, clefX, "alto");
            renderClef(gui, 2, clefX, "bass");
        }

        for (int i = 0; i < columns(); i++) {
            renderStaff(gui, i);
        }
    }

    protected void renderClef(GuiGraphics gui, int index, int x, String clefName) {
        RenderSystem.enableBlend();

        gui.blit(InstrumentResources.getInternalResourceFromGlob("background/clef/"+clefName+".png"),
            x, grid.getY() + NoteGrid.getPaddingVert() + getLayerAddition(index) - 5,
            0, 0,

            CLEF_WIDTH, CLEF_HEIGHT,
            CLEF_WIDTH, CLEF_HEIGHT
        );

        RenderSystem.disableBlend();
    }
    protected void renderStaff(final GuiGraphics gui, final int index) {
        RenderSystem.enableBlend();

        gui.blit(InstrumentResources.getInternalResourceFromGlob("background/staff.png"),
            grid.getX() + 2, grid.getY() + NoteGrid.getPaddingVert() + getLayerAddition(index),
            0, 0,
            
            grid.getWidth() - 5, getNoteSize(),
            grid.getWidth() - 5, getNoteSize()
        );

        RenderSystem.disableBlend();
    }

    /**
     * Used for background rendering while determining how deep to go down
     */
    protected int getLayerAddition(final int index) {
        return index * (getNoteSize() + NoteGrid.getPaddingVert()*2);
    }


    public InstrumentMidiReceiver initMidiReceiver() {
        return ((rows() != 7) || isSSTI()) ? null : new GridInstrumentMidiReceiver(this);
    }
    
}
