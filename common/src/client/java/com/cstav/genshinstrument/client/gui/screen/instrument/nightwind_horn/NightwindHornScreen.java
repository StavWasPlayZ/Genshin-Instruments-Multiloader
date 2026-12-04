package com.cstav.genshinstrument.client.gui.screen.instrument.nightwind_horn;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.NoteFactory;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid.GridInstrumentScreen;
import com.cstav.genshinstrument.sound.GISounds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;

@Environment(EnvType.CLIENT)
public class NightwindHornScreen extends GridInstrumentScreen {
    public static final ResourceLocation INSTRUMENT_ID = new ResourceLocation(GInstrumentMod.MODID, "nightwind_horn");

    public NightwindHornScreen() {
        super(INSTRUMENT_ID);
    }


    @Override
    protected void addNotes(final NoteFactory notes) {
        notes.heldGrid(GISounds.NIGHTWIND_HORN);
    }

    @Override
    public int columns() {
        return 2;
    }
}
