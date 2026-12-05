package com.cstav.genshinstrument.networking;

import java.util.List;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SHeldNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.CloseInstrumentPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.NotifyInstrumentOpenPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.OpenInstrumentPacket;

import com.cstav.genshinstrument.networking.packet.instrument.s2c.S2CHeldNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.S2CNoteSoundPacket;
import net.minecraft.server.level.ServerPlayer;

/**
 * GI's own packets, under the {@code genshinstrument} namespace.
 * Plugin mods register theirs through a {@link ModPacketHandler} of their own.
 */
public class GIPacketHandler {

    /**
     * Network protocol version. Loaders that negotiate one (NeoForge's payload negotiation)
     * refuse to connect when the two sides disagree. Architectury's networking
     * negotiates none, so the NeoForge module registers an unused payload carrying it.
     * <p>
     * Bump this whenever a packet's wire format, or the packet list itself, changes.
     *
     * @apiNote Set to {@code 6.0} for the move to Multiloader.
     */
    public static final String PROTOCOL_VERSION = "6.0";

    private static final ModPacketHandler HANDLER = new ModPacketHandler(GInstrumentMod.MODID,
        List.of(
            S2CNoteSoundPacket.class, OpenInstrumentPacket.class,
            NotifyInstrumentOpenPacket.class,
            S2CHeldNoteSoundPacket.class
        ),
        List.of(
            CloseInstrumentPacket.class,
            C2SNoteSoundPacket.class, C2SHeldNoteSoundPacket.class
        )
    );


    /**
     * @see ModPacketHandler#register()
     */
    public static void register() {
        HANDLER.register();
    }

    public static void sendToServer(final IModPacket packet) {
        HANDLER.sendToServer(packet);
    }
    public static void sendToClient(final IModPacket packet, final ServerPlayer player) {
        HANDLER.sendToClient(packet, player);
    }

}
