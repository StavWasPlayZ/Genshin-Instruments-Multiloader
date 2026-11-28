package com.cstav.genshinstrument.forge.platform;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.networking.GIPacketHandler;
import com.cstav.genshinstrument.networking.IModPacket;
import com.cstav.genshinstrument.networking.PacketDirection;
import com.cstav.genshinstrument.platform.services.INetworkHelper;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class ForgeNetworkHelper implements INetworkHelper {

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
        new ResourceLocation(GInstrumentMod.MODID, "main"),
        () -> GIPacketHandler.PROTOCOL_VERSION,
        GIPacketHandler.PROTOCOL_VERSION::equals,
        GIPacketHandler.PROTOCOL_VERSION::equals
    );

    /**
     * Forge keys packets by registration index, which is why common registers every
     * packet on both sides in a fixed order.
     */
    private int index = 0;

    @Override
    public <T extends IModPacket> void register(final Class<T> packetClass, final PacketDirection direction) {
        CHANNEL.registerMessage(index++, packetClass,
            IModPacket::write,
            (buf) -> IModPacket.decode(packetClass, buf),
            (packet, context) -> {
                final NetworkEvent.Context ctx = context.get();

                ctx.enqueueWork(() -> packet.handle(playerFor(ctx, direction)));
                ctx.setPacketHandled(true);
            },
            Optional.of(netDirection(direction))
        );
    }

    private static NetworkDirection netDirection(final PacketDirection direction) {
        return (direction == PacketDirection.C2S)
            ? NetworkDirection.PLAY_TO_SERVER
            : NetworkDirection.PLAY_TO_CLIENT;
    }

    /**
     * The player a handler should receive: the sender for C2S, the local player for S2C.
     */
    private static Player playerFor(final NetworkEvent.Context ctx, final PacketDirection direction) {
        return (direction == PacketDirection.C2S)
            ? ctx.getSender()
            : DistExecutor.safeCallWhenOn(Dist.CLIENT, () -> ForgeClientNetworking::localPlayer);
    }


    @Override
    public void sendToServer(final IModPacket packet) {
        CHANNEL.sendToServer(packet);
    }

    @Override
    public void sendToClient(final IModPacket packet, final ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

}
