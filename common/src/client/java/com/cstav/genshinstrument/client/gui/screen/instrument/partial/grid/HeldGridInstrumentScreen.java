package com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.IHeldInstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.NoteFactory;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;

/**
 * @deprecated Extend {@link GridInstrumentScreen} and add the notes with {@link NoteFactory#heldGrid}
 */
@Deprecated
@Environment(EnvType.CLIENT)
public abstract class HeldGridInstrumentScreen extends GridInstrumentScreen implements IHeldInstrumentScreen {

    protected HeldGridInstrumentScreen(final ResourceLocation instrumentId) {
        super(instrumentId);
    }
    @Deprecated
    public HeldGridInstrumentScreen() {}

    public abstract HeldNoteSound[] getInitHeldNoteSounds();

    @Override
    protected void addNotes(final NoteFactory notes) {
        notes.heldGrid(getInitHeldNoteSounds());
    }

    @Override
    public void setHeldNoteSounds(final HeldNoteSound[] heldNoteSounds) {
        notes().setHeldSounds(heldNoteSounds);
    }
    @Override
    public HeldNoteSound[] getHeldNoteSounds() {
        return notes().getHeldSounds();
    }
}
