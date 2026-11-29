package com.cstav.genshinstrument.networking;

import dev.architectury.networking.NetworkManager;
import dev.architectury.networking.NetworkManager.Side;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.Locale;

/**
 * Registers and sends one mod's {@link IModPacket}s over Architectury's networking.
 * <p>
 * A packet's channel id is {@code <namespace>:<its class's simple name, lowercased>},
 * so each mod's packets live under its own namespace.
 *
 * @implNote GI's own handler is {@link GIPacketHandler}; addons create their own.
 */
public class ModPacketHandler {

    private final String namespace;
    private final List<Class<? extends IModPacket>> s2cPackets, c2sPackets;

    /**
     * @param namespace The namespace of every packet's channel id, normally the mod ID
     * @param s2cPackets The packets the server sends to clients
     * @param c2sPackets The packets clients send to the server
     */
    public ModPacketHandler(final String namespace,
                            final List<Class<? extends IModPacket>> s2cPackets,
                            final List<Class<? extends IModPacket>> c2sPackets) {
        this.namespace = namespace;
        this.s2cPackets = List.copyOf(s2cPackets);
        this.c2sPackets = List.copyOf(c2sPackets);
    }


    /**
     * Registers a receiver for every packet on the side that handles it.
     * Receivers are per direction, so a packet arriving from the wrong side is dropped.
     */
    public void register() {
        c2sPackets.forEach((packet) -> registerReceiver(Side.C2S, packet));

        // Client receivers only exist on a physical client
        if (Platform.getEnvironment() == Env.CLIENT) {
            s2cPackets.forEach((packet) -> registerReceiver(Side.S2C, packet));
        }
    }

    private <T extends IModPacket> void registerReceiver(final Side side, final Class<T> packetClass) {
        NetworkManager.registerReceiver(side, id(packetClass), (buf, context) -> {
            // Decode on the network thread - the buffer is not valid past this call.
            final T packet = IModPacket.decode(packetClass, buf);
            // decode already logged the failure
            if (packet != null) {
                context.queue(() -> packet.handle(context.getPlayer()));
            }
        });
    }


    /**
     * @return The channel id the given packet class is registered under
     * @throws IllegalArgumentException If the packet is not one of this handler's.
     * Its receiver would be registered elsewhere, if anywhere, so sending it here would silently drop it.
     */
    public ResourceLocation id(final Class<? extends IModPacket> packetType) {
        if (!s2cPackets.contains(packetType) && !c2sPackets.contains(packetType))
            throw new IllegalArgumentException(packetType.getName() + " is not a packet of " + namespace);

        return new ResourceLocation(namespace, packetType.getSimpleName().toLowerCase(Locale.ENGLISH));
    }


    public void sendToServer(final IModPacket packet) {
        NetworkManager.sendToServer(id(packet.getClass()), write(packet));
    }
    public void sendToClient(final IModPacket packet, final ServerPlayer player) {
        NetworkManager.sendToPlayer(player, id(packet.getClass()), write(packet));
    }

    private static FriendlyByteBuf write(final IModPacket packet) {
        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        packet.write(buf);

        return buf;
    }

}
