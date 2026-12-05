package com.cstav.genshinstrument.forge;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.forge.client.ForgeClientInit;
import com.cstav.genshinstrument.networking.GIPacketHandler;

import dev.architectury.platform.forge.EventBuses;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.network.NetworkRegistry;

@Mod(GInstrumentMod.MODID)
public class GenshinInstrumentForge {

    public GenshinInstrumentForge() {
        EventBuses.registerModEventBus(GInstrumentMod.MODID, FMLJavaModLoadingContext.get().getModEventBus());

        // Empty channel.
        // Exists only to keep Forge's handshake refusing mismatched GI versions.
        NetworkRegistry.newSimpleChannel(
            new ResourceLocation(GInstrumentMod.MODID, "main"),
            () -> GIPacketHandler.PROTOCOL_VERSION,
            GIPacketHandler.PROTOCOL_VERSION::equals,
            GIPacketHandler.PROTOCOL_VERSION::equals
        );

        GInstrumentMod.init();

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ForgeClientInit::init);
    }

}
