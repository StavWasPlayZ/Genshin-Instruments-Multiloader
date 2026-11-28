package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.networking.IModPacket;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

/**
 * The client half of {@link FabricNetworkHelper}.
 */
@Environment(EnvType.CLIENT)
public class FabricClientNetworking implements FabricNetworkHelper.ClientHalf {

    @Override
    public <T extends IModPacket> void registerReceiver(final Class<T> packetClass) {
        ClientPlayNetworking.registerGlobalReceiver(
            IModPacket.id(packetClass),
            (client, handler, buf, responseSender) -> {
                // Decode on the network thread - the buffer is not valid past this call.
                final T packet = IModPacket.decode(packetClass, buf);
                client.execute(() -> packet.handle(client.player));
            }
        );
    }

    @Override
    public void sendToServer(final IModPacket packet) {
        ClientPlayNetworking.send(packet.id(), FabricNetworkHelper.write(packet));
    }

}
