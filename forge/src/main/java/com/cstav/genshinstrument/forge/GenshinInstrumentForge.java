package com.cstav.genshinstrument.forge;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.ClientInitiator;
import com.cstav.genshinstrument.forge.platform.ForgeRegistryHelper;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge entrypoint. Ordering here is load-bearing.
 */
@Mod(GInstrumentMod.MODID)
public class GenshinInstrumentForge {

    public GenshinInstrumentForge() {
        final IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        // init() first: it class-loads the registry holders, which is what creates the
        // DeferredRegisters that attachAll then hands to the bus. Providers created
        // after this point would never be filled.
        GInstrumentMod.init();
        ForgeRegistryHelper.attachAll(modEventBus);

        // Client init runs during mod construction, NOT from FMLClientSetupEvent.
        //
        // It queues keybinds and a resource reload listener, and Forge posts
        // RegisterKeyMappingsEvent and RegisterClientReloadListenersEvent from within
        // Minecraft's constructor - whereas the setup events run later still, off the
        // first resource reload that ClientModLoader.begin registers a listener for.
        // Mod construction is the only point that precedes both, so registering from
        // client setup would silently drop everything queued here.
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientInitiator::initClient);
    }

}
