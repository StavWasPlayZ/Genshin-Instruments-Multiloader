package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.networking.IModPacket;
import com.cstav.genshinstrument.networking.PacketDirection;
import com.cstav.genshinstrument.platform.services.INetworkHelper;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.List;

public class FabricNetworkHelper implements INetworkHelper {

    /**
     * The client half of networking, which lives in the client source set.
     */
    public interface ClientHalf {
        <T extends IModPacket> void registerReceiver(Class<T> packetClass);
        void sendToServer(IModPacket packet);
    }

    private static final List<Class<? extends IModPacket>> S2C_PACKETS = new ArrayList<>();
    private static ClientHalf client;

    /**
     * Called by the client entrypoint. Main entrypoints all run before it,
     * so S2C packets registered there are queued until now.
     */
    public static void installClient(final ClientHalf clientHalf) {
        client = clientHalf;
        S2C_PACKETS.forEach(clientHalf::registerReceiver);
    }


    @Override
    public <T extends IModPacket> void register(final Class<T> packetClass, final PacketDirection direction) {
        switch (direction) {
            case C2S -> ServerPlayNetworking.registerGlobalReceiver(
                IModPacket.id(packetClass),
                (server, player, handler, buf, responseSender) -> {
                    // Decode on the network thread - the buffer is not valid past this call.
                    final T packet = IModPacket.decode(packetClass, buf);
                    server.execute(() -> packet.handle(player));
                }
            );

            // Registering a client receiver is only legal on a physical client.
            // On a server, the packet stays queued.
            case S2C -> {
                S2C_PACKETS.add(packetClass);
                if (client != null)
                    client.registerReceiver(packetClass);
            }
        }
    }

    @Override
    public void sendToServer(final IModPacket packet) {
        if (client == null)
            throw new IllegalStateException("Cannot send a packet to the server without a client");

        client.sendToServer(packet);
    }

    @Override
    public void sendToClient(final IModPacket packet, final ServerPlayer player) {
        ServerPlayNetworking.send(player, packet.id(), write(packet));
    }


    static FriendlyByteBuf write(final IModPacket packet) {
        final FriendlyByteBuf buf = PacketByteBufs.create();
        packet.write(buf);

        return buf;
    }

}
