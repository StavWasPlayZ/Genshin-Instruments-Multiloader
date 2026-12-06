package com.cstav.genshinstrument.networking;

import dev.architectury.networking.NetworkManager;
import dev.architectury.networking.NetworkManager.PacketContext;
import dev.architectury.networking.NetworkManager.Side;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;

/**
 * Registers and sends one mod's {@link IModPacket}s over Architectury's networking.
 * <p>
 * A packet's channel id is {@code <namespace>:<its class's simple name, lowercased>},
 * so each mod's packets live under its own namespace.
 * On the wire, each packet travels inside a {@link ModPayload} of its own payload type.
 *
 * @implNote GI's own handler is {@link GIPacketHandler}; plugin mods create their own.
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
     * <p>
     * Must run during mod initialization, before the loader collects payload types.
     */
    public void register() {
        c2sPackets.forEach((packet) -> registerReceiver(Side.C2S, packet));

        // Client receivers only exist on a physical client.
        // A dedicated server only needs to know how to encode them.
        if (Platform.getEnvironment() == Env.CLIENT) {
            s2cPackets.forEach((packet) -> registerReceiver(Side.S2C, packet));
        } else {
            s2cPackets.forEach(this::registerPayloadType);
        }
    }

    private <T extends IModPacket> void registerReceiver(final Side side, final Class<T> packetClass) {
        NetworkManager.registerReceiver(side, type(packetClass), codec(packetClass), ModPacketHandler::receive);
    }

    private <T extends IModPacket> void registerPayloadType(final Class<T> packetClass) {
        NetworkManager.registerS2CPayloadType(type(packetClass), codec(packetClass));
    }

    private static <T extends IModPacket> void receive(final ModPayload<T> payload, final PacketContext context) {
        final T packet = payload.packet();
        // decode already logged the failure
        if (packet != null) {
            context.queue(() -> packet.handle(context.getPlayer()));
        }
    }


    /**
     * @return The channel id the given packet class is registered under
     * @throws IllegalArgumentException If the packet is not one of this handler's.
     * Its receiver would be registered elsewhere, if anywhere, so sending it here would silently drop it.
     */
    public ResourceLocation id(final Class<? extends IModPacket> packetType) {
        if (!s2cPackets.contains(packetType) && !c2sPackets.contains(packetType))
            throw new IllegalArgumentException(packetType.getName() + " is not a packet of " + namespace);

        return ResourceLocation.fromNamespaceAndPath(namespace, packetType.getSimpleName().toLowerCase(Locale.ENGLISH));
    }

    /**
     * @return The payload type the given packet class travels as
     * @throws IllegalArgumentException If the packet is not one of this handler's
     * @see #id
     */
    public <T extends IModPacket> CustomPacketPayload.Type<ModPayload<T>> type(final Class<T> packetType) {
        return new CustomPacketPayload.Type<>(id(packetType));
    }

    /**
     * Writes a payload through its packet's {@link IModPacket#write}, and reads it back
     * through the packet's buffer constructor (see {@link IModPacket#decode}).
     * A packet that fails to decode becomes a payload without one, which receivers drop.
     */
    private <T extends IModPacket> StreamCodec<RegistryFriendlyByteBuf, ModPayload<T>> codec(final Class<T> packetType) {
        final CustomPacketPayload.Type<ModPayload<T>> type = type(packetType);

        return StreamCodec.of(
            (buf, payload) -> payload.requirePacket().write(buf),
            (buf) -> {
                final T packet = IModPacket.decode(packetType, buf);

                // A payload is the last thing in its packet. Whatever a failed decode left
                // unread would otherwise fail the whole packet, and disconnect the sender.
                if (packet == null) {
                    buf.skipBytes(buf.readableBytes());
                }

                return new ModPayload<>(type, packet);
            }
        );
    }


    public void sendToServer(final IModPacket packet) {
        NetworkManager.sendToServer(payload(packet));
    }
    public void sendToClient(final IModPacket packet, final ServerPlayer player) {
        NetworkManager.sendToPlayer(player, payload(packet));
    }

    @SuppressWarnings("unchecked")
    private <T extends IModPacket> ModPayload<T> payload(final T packet) {
        return new ModPayload<>(type((Class<T>) packet.getClass()), packet);
    }


    /**
     * The payload one {@link IModPacket} travels in.
     *
     * @param packet The packet, or null if it failed to decode
     */
    public record ModPayload<T extends IModPacket>(Type<ModPayload<T>> type, @Nullable T packet)
            implements CustomPacketPayload {

        private T requirePacket() {
            if (packet == null)
                throw new IllegalStateException("Cannot encode a " + type.id() + " payload without a packet");

            return packet;
        }
    }

}
