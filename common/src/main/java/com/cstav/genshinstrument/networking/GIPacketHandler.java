package com.cstav.genshinstrument.networking;

import java.util.List;

import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SHeldNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.CloseInstrumentPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.NotifyInstrumentOpenPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.OpenInstrumentPacket;

import com.cstav.genshinstrument.networking.packet.instrument.s2c.S2CHeldNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.S2CNoteSoundPacket;
import com.cstav.genshinstrument.platform.Services;
import net.minecraft.server.level.ServerPlayer;

public class GIPacketHandler {

    /**
     * Network protocol version. Loaders that negotiate one (Forge's channel handshake)
     * refuse to connect when the two sides disagree.
     * <p>
     * Bump this whenever a packet's wire format, or the packet list itself, changes.
     *
     * @apiNote Set to {@code 6.0} for the move to Multiloader.
     */
    public static final String PROTOCOL_VERSION = "6.0";

    private static final List<Class<? extends IModPacket>>
        S2C_PACKETS = List.of(
            S2CNoteSoundPacket.class, OpenInstrumentPacket.class,
            NotifyInstrumentOpenPacket.class,
            S2CHeldNoteSoundPacket.class
        ),
        C2S_PACKETS = List.of(
            CloseInstrumentPacket.class,
            C2SNoteSoundPacket.class, C2SHeldNoteSoundPacket.class
        )
    ;


    /**
     * Registers every packet, in a fixed order, regardless of side.
     * <p>
     * This is deliberately not split per side the way the Fabric donor had it:
     * Forge's channel keys packets by registration index, so both sides must walk
     * the same list in the same order or those indices disagree. Which side
     * actually listens is the implementation's concern.
     */
    public static void register() {
        S2C_PACKETS.forEach((packet) -> Services.network().register(packet, PacketDirection.S2C));
        C2S_PACKETS.forEach((packet) -> Services.network().register(packet, PacketDirection.C2S));
    }


    public static void sendToServer(final IModPacket packet) {
        Services.network().sendToServer(packet);
    }
    public static void sendToClient(final IModPacket packet, final ServerPlayer player) {
        Services.network().sendToClient(packet, player);
    }

}
