package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.held;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButtonRenderer;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior.HeldPlayBehavior;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Supplier;

/**
 * @deprecated {@link NoteButtonRenderer} renders held notes too, as driven by their {@link HeldPlayBehavior}
 */
@Deprecated
@Environment(EnvType.CLIENT)
public class HeldNoteButtonRenderer extends NoteButtonRenderer {

    public HeldNoteButtonRenderer(NoteButton noteButton, Supplier<ResourceLocation> noteTextureProvider) {
        super(noteButton, noteTextureProvider);
    }

    public void playHold() {
        noteAnimation.play(foreignPlaying);
    }
}
