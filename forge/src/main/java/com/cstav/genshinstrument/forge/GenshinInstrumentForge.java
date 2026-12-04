package com.cstav.genshinstrument.forge;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.forge.client.ForgeClientInit;
import com.cstav.genshinstrument.forge.platform.ForgeRegistryHelper;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(GInstrumentMod.MODID)
public class GenshinInstrumentForge {

    public GenshinInstrumentForge() {
        final IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        GInstrumentMod.init();
        modEventBus.addListener((FMLCommonSetupEvent event) -> ForgeRegistryHelper.verifyAll());

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ForgeClientInit::init);
    }

}
