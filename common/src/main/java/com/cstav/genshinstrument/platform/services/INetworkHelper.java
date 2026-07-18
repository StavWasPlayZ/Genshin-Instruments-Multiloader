package com.cstav.genshinstrument.platform.services;

import com.cstav.genshinstrument.networking.IModPacket;
import com.cstav.genshinstrument.networking.PacketDirection;

import net.minecraft.server.level.ServerPlayer;

/**
 * Moves {@link IModPacket}s between sides.
 * <p>
 * Note that {@link #register} is side-agnostic and must be called for every packet
 * on both physical sides, during initialization. Forge's channel assigns each packet
 * an index by registration order, and those indices have to line up between client
 * and server; deciding what to actually listen for is the implementation's problem,
 * not the caller's.
 *
 * @author StavWasPlayZ
 */
public interface INetworkHelper {

    /**
     * Registers a packet type. The class must expose a constructor taking a
     * {@code FriendlyByteBuf}.
     * <p>
     * Call for every packet, on every side, in a consistent order.
     */
    <T extends IModPacket> void register(Class<T> packetClass, PacketDirection direction);

    /**
     * Sends a packet from this client to the server.
     */
    void sendToServer(IModPacket packet);

    /**
     * Sends a packet from this server to the given player.
     */
    void sendToClient(IModPacket packet, ServerPlayer player);

}
