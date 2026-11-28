package com.cstav.genshinstrument.forge.client;

import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.GridInstrumentOptionsScreen;
import com.cstav.genshinstrument.client.keyMaps.InstrumentKeyMappings;
import com.cstav.genshinstrument.forge.GenshinInstrumentForge;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.client.settings.IKeyConflictContext;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * Forge client init. Runs during mod construction - see {@link GenshinInstrumentForge}.
 */
public class ForgeClientInit {

    /**
     * Active only inside an instrument screen, and conflicting only with itself.
     * Same as the previous Forge build's. Architectury cannot express this.
     */
    private static final IKeyConflictContext INSTRUMENT_SCREEN_CONTEXT = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            return Minecraft.getInstance().screen instanceof InstrumentScreen;
        }

        @Override
        public boolean conflicts(final IKeyConflictContext other) {
            return this == other;
        }
    };

    public static void init() {
        ClientInitiator.initClient();

        InstrumentKeyMappings.TRANSPOSE_UP_MODIFIER.setKeyConflictContext(INSTRUMENT_SCREEN_CONTEXT);
        InstrumentKeyMappings.TRANSPOSE_DOWN_MODIFIER.setKeyConflictContext(INSTRUMENT_SCREEN_CONTEXT);

        ModLoadingContext.get().registerExtensionPoint(ConfigScreenFactory.class,
            () -> new ConfigScreenFactory((minecraft, screen) -> new GridInstrumentOptionsScreen(screen))
        );
    }

}
