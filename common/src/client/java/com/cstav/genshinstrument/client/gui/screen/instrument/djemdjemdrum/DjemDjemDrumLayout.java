package com.cstav.genshinstrument.client.gui.screen.instrument.djemdjemdrum;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.IInstrumentLayout;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.layouts.EqualSpacingLayout;
import net.minecraft.client.gui.layouts.EqualSpacingLayout.Orientation;

/**
 * Two rows of two pad pairs each
 */
@Environment(EnvType.CLIENT)
public class DjemDjemDrumLayout implements IInstrumentLayout {
    @Override
    public int arrange(final InstrumentScreen screen) {
        final EqualSpacingLayout layout1 = createRow(screen, 0),
            layout2 = createRow(screen, 1);

        // Make layout magic
        layout1.arrangeElements();
        layout2.arrangeElements();

        layout1.setPosition((screen.width - layout1.getWidth()) / 2, (int)(screen.height * .8f));
        layout2.setPosition((screen.width - layout2.getWidth()) / 2, layout1.getY() - layout1.getHeight() - 10);

        layout1.arrangeElements();
        layout2.arrangeElements();

        return screen.height/2 + 25;
    }

    private static EqualSpacingLayout createRow(final InstrumentScreen screen, final int row) {
        final int noteSize = screen.getNoteSize();

        final EqualSpacingLayout generalLayout = new EqualSpacingLayout(
            0, 0,
            (int)(screen.width/2f), noteSize,
            Orientation.HORIZONTAL
        );

        final EqualSpacingLayout leftLayout = new EqualSpacingLayout(
            0, 0,
            -40, noteSize,
            Orientation.HORIZONTAL
        );

        final EqualSpacingLayout rightLayout = new EqualSpacingLayout(
            0, 0,
            -40, noteSize,
            Orientation.HORIZONTAL
        );

        leftLayout.addChild(getNote(screen, row, 1));
        leftLayout.addChild(getNote(screen, row, 0));
        rightLayout.addChild(getNote(screen, row, 3));
        rightLayout.addChild(getNote(screen, row, 2));

        generalLayout.addChild(leftLayout);
        generalLayout.addChild(rightLayout);

        return generalLayout;
    }

    private static DjemDjemDrumNoteButton getNote(final InstrumentScreen screen, final int row, final int column) {
        return screen.notes().stream()
            .map((note) -> (DjemDjemDrumNoteButton) note)
            .filter((note) -> (note.row == row) && (note.column == column))
            .findFirst().orElseThrow();
    }
}
