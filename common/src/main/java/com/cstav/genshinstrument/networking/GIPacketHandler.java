package com.cstav.genshinstrument.networking;

import java.util.List;

import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SHeldNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.CloseInstrumentPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.NotifyInstrumentOpenPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.OpenInstrumentPacket;

import com.cstav.genshinstrument.networking.packet.instrument.s2c.S2CHeldNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.S2CNoteSoundPacket;
import dev.architectury.networking.NetworkManager;
import dev.architectury.networking.NetworkManager.Side;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public class GIPacketHandler {

    /**
     * Network protocol version. Loaders that negotiate one (Forge's channel handshake)
     * refuse to connect when the two sides disagree. Architectury's networking
     * negotiates none, so the Forge module registers an empty channel carrying it.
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
     * Registers a receiver for every packet on the side that handles it.
     * Receivers are per direction, so a packet arriving from the wrong side is dropped.
     */
    public static void register() {
        C2S_PACKETS.forEach((packet) -> registerReceiver(Side.C2S, packet));

        // Client receivers only exist on a physical client
        if (Platform.getEnvironment() == Env.CLIENT) {
            S2C_PACKETS.forEach((packet) -> registerReceiver(Side.S2C, packet));
        }
    }

    private static <T extends IModPacket> void registerReceiver(final Side side, final Class<T> packetClass) {
        NetworkManager.registerReceiver(side, IModPacket.id(packetClass), (buf, context) -> {
            // Decode on the network thread - the buffer is not valid past this call.
            final T packet = IModPacket.decode(packetClass, buf);
            // decode already logged the failure
            if (packet != null) {
                context.queue(() -> packet.handle(context.getPlayer()));
            }
        });
    }


    public static void sendToServer(final IModPacket packet) {
        NetworkManager.sendToServer(packet.id(), write(packet));
    }
    public static void sendToClient(final IModPacket packet, final ServerPlayer player) {
        NetworkManager.sendToPlayer(player, packet.id(), write(packet));
    }

    private static FriendlyByteBuf write(final IModPacket packet) {
        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        packet.write(buf);

        return buf;
    }

}
