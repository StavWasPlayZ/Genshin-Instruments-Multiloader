package com.cstav.genshinstrument.forge.client;

import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.GridInstrumentOptionsScreen;
import com.cstav.genshinstrument.forge.GenshinInstrumentForge;
import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * Forge client init. Runs during mod construction - see {@link GenshinInstrumentForge}.
 */
public class ForgeClientInit {

    public static void init() {
        ClientInitiator.initClient();

        ModLoadingContext.get().registerExtensionPoint(ConfigScreenFactory.class,
            () -> new ConfigScreenFactory((minecraft, screen) -> new GridInstrumentOptionsScreen(screen))
        );
    }

}
