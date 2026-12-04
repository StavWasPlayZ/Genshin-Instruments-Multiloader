package com.cstav.genshinstrument.client.gui.screen.instrument.djemdjemdrum;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.IInstrumentLayout;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.NoteFactory;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.InstrumentOptionsScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;


@Environment(EnvType.CLIENT)
public class DjemDjemDrumScreen extends InstrumentScreen {
    public static final ResourceLocation INSTRUMENT_ID = new ResourceLocation(GInstrumentMod.MODID, "djem_djem_drum");

    public static final String[] NOTE_LAYOUT = {
        "C#", "C#", "F", "Bb",
        "C#", "C", "F", "F",
    };

    public DjemDjemDrumScreen() {
        super(INSTRUMENT_ID);
    }


    @Override
    protected void addNotes(final NoteFactory notes) {
        for (int row = 0; row < 2; row++) {
            for (int column = 0; column < 4; column++) {
                final DjemDjemDrumNoteButton note = new DjemDjemDrumNoteButton(this, row, column);
                notes.tap(note, note.getKey());
            }
        }
    }

    @Override
    protected InstrumentOptionsScreen createOptionsScreen() {
        return new DjemDjemDrumOptionsScreen(this);
    }

    @Override
    protected IInstrumentLayout createLayout() {
        return new DjemDjemDrumLayout();
    }


    @Override
    public String[] noteLayout() {
        return NOTE_LAYOUT;
    }
}