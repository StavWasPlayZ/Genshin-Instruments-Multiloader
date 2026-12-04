package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.client.config.ModClientConfigs;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * The values an instrument screen starts with
 */
@Environment(EnvType.CLIENT)
public interface IInstrumentDefaults {
    /**
     * Read from the client configs
     */
    IInstrumentDefaults CONFIGS = new IInstrumentDefaults() {
        @Override
        public int pitch() {
            return ModClientConfigs.PITCH.get();
        }
        @Override
        public double volume() {
            return ModClientConfigs.VOLUME.get();
        }
    };

    int pitch();
    /**
     * @return The volume as a fraction (0 - 1)
     */
    double volume();
}
