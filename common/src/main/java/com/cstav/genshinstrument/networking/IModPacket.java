package com.cstav.genshinstrument.networking;

import com.cstav.genshinstrument.GInstrumentMod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.InvocationTargetException;

/**
 * A packet registered and sent through a {@link ModPacketHandler}, which also gives it its channel id.
 * All its implementers must have a constructor that takes a {@link FriendlyByteBuf}.
 * On the network, the buffer is a {@link RegistryFriendlyByteBuf}.
 */
public interface IModPacket {

    /**
     * Handles this packet on the receiving side. Always invoked on the game thread.
     *
     * @param player the player this packet concerns - the sender for C2S packets,
     *               the local player for S2C ones
     */
    void handle(Player player);

    default void write(FriendlyByteBuf buf) {}


    /**
     * Reconstructs a packet from its buffer, via the required
     * {@code (FriendlyByteBuf)} constructor.
     * @return The packet, or null if it couldn't be read or was ignored (see {@link IgnoredPacketException})
     */
    static <T extends IModPacket> T decode(final Class<T> packetType, final FriendlyByteBuf buf) {
        try {
            return packetType.getDeclaredConstructor(FriendlyByteBuf.class).newInstance(buf);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof IgnoredPacketException ignored) {
                GInstrumentMod.LOGGER.warn("Ignoring packet {}: {}", packetType.getSimpleName(), ignored.getMessage());
            } else {
                GInstrumentMod.LOGGER.error("Failed to decode packet {}", packetType.getSimpleName(), e.getCause());
            }
            return null;
        } catch (Exception e) {
            GInstrumentMod.LOGGER.error("Failed to decode packet {}", packetType.getSimpleName(), e);
            return null;
        }
    }

}
