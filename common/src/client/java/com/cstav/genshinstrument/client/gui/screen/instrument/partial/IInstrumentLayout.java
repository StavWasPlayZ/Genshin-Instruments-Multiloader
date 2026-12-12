package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.client.config.ModClientConfigs;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Places the notes of an instrument on its screen, and draws what is behind them
 */
@Environment(EnvType.CLIENT)
public interface IInstrumentLayout {
    /**
     * Positions the {@link InstrumentScreen#notes() notes} of the screen for its current size.
     * Called on every screen init, before the notes are initialized.
     * @return The vertical center of the instrument options button
     */
    int arrange(InstrumentScreen screen);

    /**
     * Renders behind the notes, while {@link ModClientConfigs#RENDER_BACKGROUND} is enabled
     * @param color The ARGB tint to draw the background in
     */
    default void renderBackground(InstrumentScreen screen, GuiGraphicsExtractor gui, int color) {}
}
