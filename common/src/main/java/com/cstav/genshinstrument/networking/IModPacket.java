package com.cstav.genshinstrument.networking;

import com.cstav.genshinstrument.GInstrumentMod;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;

/**
 * An interface for all packets under the Genshin Instruments mod.
 * All its implementers must have a constructor that takes a {@link FriendlyByteBuf}.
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
     * This packet's channel id.
     */
    default ResourceLocation id() {
        return id(getClass());
    }

    /**
     * The channel id a packet class is registered under.
     */
    static ResourceLocation id(final Class<? extends IModPacket> packetType) {
        return new ResourceLocation(
            GInstrumentMod.MODID,
            packetType.getSimpleName().toLowerCase(Locale.ENGLISH)
        );
    }

    /**
     * Reconstructs a packet from its buffer, via the required
     * {@code (FriendlyByteBuf)} constructor.
     */
    static <T extends IModPacket> T decode(final Class<T> packetType, final FriendlyByteBuf buf) {
        try {
            return packetType.getDeclaredConstructor(FriendlyByteBuf.class).newInstance(buf);
        } catch (Exception e) {
            GInstrumentMod.LOGGER.error("Failed to decode packet {}", packetType.getSimpleName(), e);
            return null;
        }
    }

}
