package com.cstav.genshinstrument.client.gui.screen.instrument.gloriousdrum;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.IInstrumentLayout;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.NoteFactory;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.InstrumentOptionsScreen;
import com.cstav.genshinstrument.client.midi.InstrumentMidiReceiver;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;

@Environment(EnvType.CLIENT)
public class AratakisGreatAndGloriousDrumScreen extends InstrumentScreen {
    public static final ResourceLocation INSTRUMENT_ID = new ResourceLocation(GInstrumentMod.MODID, "glorious_drum");
    public static final String[] NOTE_LAYOUT = {"D", "G"};

    public AratakisGreatAndGloriousDrumScreen() {
        super(INSTRUMENT_ID);
    }


    @Override
    protected void addNotes(final NoteFactory notes) {
        for (final GloriousDrumButtonType type : GloriousDrumButtonType.values()) {
            addButton(notes, type, false);
            addButton(notes, type, true);
        }
    }
    private void addButton(final NoteFactory notes, final GloriousDrumButtonType type, final boolean isRight) {
        final GloriousDrumNoteButton note = new GloriousDrumNoteButton(type, isRight, this);
        notes.tap(note, note.getKey());
    }

    @Override
    protected InstrumentOptionsScreen createOptionsScreen() {
        return new GloriousDrumOptionsScreen(this);
    }


    @Override
    protected IInstrumentLayout createLayout() {
        return new GloriousDrumLayout();
    }


    @Override
    public String[] noteLayout() {
        return NOTE_LAYOUT;
    }

    @Override
    protected InstrumentMidiReceiver createMidiReceiver() {
        return new GloriousDrumMidiReceiver(this);
    }
}
