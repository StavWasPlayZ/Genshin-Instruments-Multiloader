package com.cstav.genshinstrument.client.gui.screen.instrument.ukulele;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentThemeLoader;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButtonRenderer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

import java.util.function.Supplier;

@Environment(EnvType.CLIENT)
public class UkuleleNoteButtonRenderer extends NoteButtonRenderer {
    protected final Identifier
        topColumnNotePressedLocation,
        topColumnNoteReleasedLocation,
        topColumnNoteHoverLocation
    ;

    public UkuleleNoteButtonRenderer(NoteButton noteButton, Supplier<Identifier> labelTextureProvider) {
        super(noteButton, labelTextureProvider);

        topColumnNotePressedLocation = getResourceFromRoot("note/top_pressed.png");
        topColumnNoteReleasedLocation = getResourceFromRoot("note/top_released.png");
        topColumnNoteHoverLocation = getResourceFromRoot("note/top_hovered.png");
    }


    private UkuleleNoteButton getButton() {
        return (UkuleleNoteButton) noteButton;
    }


    @Override
    protected Identifier getNoteReleasedLocation() {
        return getTopColumnOverride(topColumnNoteReleasedLocation, super.getNoteReleasedLocation());
    }
    @Override
    protected Identifier getNotePressedLocation() {
        return getTopColumnOverride(topColumnNotePressedLocation, super.getNotePressedLocation());
    }
    @Override
    protected Identifier getNoteHoverLocation() {
        return getTopColumnOverride(topColumnNoteHoverLocation, super.getNoteHoverLocation());
    }

    private Identifier getTopColumnOverride(final Identifier newLocation, final Identifier superLocation) {
        if (getButton().ukuleleScreen().isTopRegular())
            return superLocation;

        if (getButton().column == 0) {
            return newLocation;
        }

        return superLocation;
    }


    @Override
    protected void renderNote(GuiGraphicsExtractor gui, InstrumentThemeLoader themeLoader) {
        if (getButton().ukuleleScreen().isTopRegular()) {
            super.renderNote(gui, themeLoader);
            return;
        }

        if (getButton().column != 0) {
            super.renderNote(gui, themeLoader);
            return;
        }

        final int noteWidth = noteButton.getWidth(), noteHeight = noteButton.getHeight();
        final int noteX = noteButton.getX(), noteY = noteButton.getY();

        final float scaleMultiplier = noteButton.getWidth() / ((float)noteButton.instrumentScreen.getNoteSize()/2);

        gui.pose().pushMatrix();
        gui.pose().scale(scaleMultiplier, scaleMultiplier);

        gui.centeredText(
            Minecraft.getInstance().font, getButton().getChordNameOfRow(),
            (int)((noteX + noteWidth/2f) / scaleMultiplier),
            (int)((noteY + noteHeight/4f + 2) / scaleMultiplier),

            ((noteButton.isPlaying() && !noteAnimation.isForeign())
                ? themeLoader.labelPressed(noteButton)
                : themeLoader.labelReleased(noteButton)
            ).getRGB()
        );

        gui.pose().popMatrix();
    }
}