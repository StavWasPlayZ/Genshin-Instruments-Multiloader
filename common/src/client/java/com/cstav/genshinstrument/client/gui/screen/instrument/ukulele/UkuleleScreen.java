package com.cstav.genshinstrument.client.gui.screen.instrument.ukulele;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentResources;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.NoteFactory;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid.GridInstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid.NoteGrid;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.grid.NoteGridButton;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.InstrumentOptionsScreen;
import com.cstav.genshinstrument.client.midi.InstrumentMidiReceiver;
import com.cstav.genshinstrument.sound.GISounds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;

@Environment(EnvType.CLIENT)
public class UkuleleScreen extends GridInstrumentScreen {
    public static final ResourceLocation INSTRUMENT_ID = new ResourceLocation(GInstrumentMod.MODID, "ukulele");

    private static final String[] NOTE_LAYOUT = {
        "C", "Dm", "Em", "F", "G", "Am", "G7",
        "C", "D", "E", "F", "G", "A", "B",
        "C", "D", "E", "F", "G", "A", "B"
    };

    public static final UkuleleThemeLoader THEME_LOADER = new UkuleleThemeLoader(INSTRUMENT_ID);

    public UkuleleScreen() {
        super(INSTRUMENT_ID);
    }

    @Override
    protected InstrumentResources createResources() {
        return new InstrumentResources(INSTRUMENT_ID, THEME_LOADER);
    }


    @Override
    public String[] noteLayout() {
        return NOTE_LAYOUT;
    }

    @Override
    protected void addNotes(final NoteFactory notes) {
        notes.grid(GISounds.UKULELE);
    }


    public Ukulele3rdOctaveType octaveType = ModClientConfigs.UKULELE_3RD_OCTAVE_TYPE.get();

    /**
     * @return Whether the 3rd octave is not used as the chord octave,
     * but a regular 3rd octave.
     */
    public boolean isTopRegular() {
        return octaveType == Ukulele3rdOctaveType.TREBLE;
    }


    @Override
    public NoteGridButton createNote(int row, int column) {
        return new UkuleleNoteButton(row, column, this);
    }

    @Override
    protected InstrumentOptionsScreen createOptionsScreen() {
        return new UkuleleOptionsScreen(this);
    }

    @Override
    protected InstrumentMidiReceiver createMidiReceiver() {
        return new UkuleleMidiReceiver(this);
    }

    // Render the chord "clef" atop and the rest to go down an octave.
    @Override
    protected NoteGrid createLayout() {
        return new NoteGrid(this) {
            @Override
            protected ResourceLocation getClef(final int index) {
                if (isTopRegular())
                    return super.getClef(index);

                return switch (index) {
                    case 0 -> resources().getResourceFromRoot("background/clef/chord.png");
                    case 1 -> NoteGrid.getClefLocation("treble");
                    case 2 -> NoteGrid.getClefLocation("alto");
                    default -> null;
                };
            }
        };
    }
}