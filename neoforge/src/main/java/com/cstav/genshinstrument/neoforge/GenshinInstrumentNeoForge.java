package com.cstav.genshinstrument.neoforge;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.neoforge.attachment.OpenStateAttachment;
import com.cstav.genshinstrument.neoforge.client.NeoForgeClientInit;
import com.cstav.genshinstrument.neoforge.platform.NeoForgeCreativeTabHelper;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;

@Mod(GInstrumentMod.MODID)
public class GenshinInstrumentNeoForge {

    public GenshinInstrumentNeoForge(final IEventBus modBus) {
        OpenStateAttachment.register(modBus);
        modBus.addListener(ProtocolPayload::register);
        modBus.addListener(NeoForgeCreativeTabHelper::onBuildContents);

        GInstrumentMod.init();

        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            NeoForgeClientInit.init(modBus);
        }
    }

}
