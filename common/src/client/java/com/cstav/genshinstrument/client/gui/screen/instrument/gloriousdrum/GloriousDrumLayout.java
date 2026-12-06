package com.cstav.genshinstrument.client.gui.screen.instrument.gloriousdrum;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.IInstrumentLayout;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.layouts.EqualSpacingLayout;
import net.minecraft.client.gui.layouts.EqualSpacingLayout.Orientation;

@Environment(EnvType.CLIENT)
public class GloriousDrumLayout implements IInstrumentLayout {
    @Override
    public int arrange(final InstrumentScreen screen) {
        final EqualSpacingLayout layout1 = createRow(screen, GloriousDrumButtonType.DON, 2),
            layout2 = createRow(screen, GloriousDrumButtonType.KA, 1.3f);

        // Make layout magic
        layout1.arrangeElements();
        layout2.arrangeElements();

        layout1.setPosition((screen.width - layout1.getWidth()) / 2, (int)(screen.height * .8f));
        layout2.setPosition((screen.width - layout2.getWidth()) / 2, layout1.getY() - layout1.getHeight()/2);

        layout1.arrangeElements();
        layout2.arrangeElements();

        return screen.height/2 + 25;
    }

    private static EqualSpacingLayout createRow(final InstrumentScreen screen, final GloriousDrumButtonType type,
                                          final float widthPercent) {
        final EqualSpacingLayout layout = new EqualSpacingLayout(
            0, 0,
            (int)(screen.width/widthPercent), screen.getNoteSize(),
            Orientation.HORIZONTAL
        );

        // Left, then right
        screen.notes().stream()
            .map((note) -> (GloriousDrumNoteButton) note)
            .filter((note) -> note.btnType == type)
            .forEach(layout::addChild);

        return layout;
    }
}
