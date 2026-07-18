package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.networking.IModPacket;
import com.cstav.genshinstrument.networking.PacketDirection;
import com.cstav.genshinstrument.platform.Services;
import com.cstav.genshinstrument.platform.services.INetworkHelper;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public class FabricNetworkHelper implements INetworkHelper {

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

            // Registering a client receiver is only legal on a physical client, and
            // FabricClientNetworking must not be class-loaded on a server at all.
            case S2C -> {
                if (Services.platform().isClient())
                    FabricClientNetworking.registerReceiver(packetClass);
            }
        }
    }

    @Override
    public void sendToServer(final IModPacket packet) {
        FabricClientNetworking.sendToServer(packet);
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
