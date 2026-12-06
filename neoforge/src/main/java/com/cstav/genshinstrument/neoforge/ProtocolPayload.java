package com.cstav.genshinstrument.neoforge;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.networking.GIPacketHandler;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.NotNull;

/**
 * A payload that is never sent.
 * <p>
 * GI's packets travel over Architectury, whose channels carry no version. This one is
 * registered as required, under {@link GIPacketHandler#PROTOCOL_VERSION}, so NeoForge's
 * negotiation refuses to connect a client and server with mismatched GI versions,
 * or with GI on only one side.
 */
public enum ProtocolPayload implements CustomPacketPayload {
    INSTANCE;

    private static final Type<ProtocolPayload> TYPE = new Type<>(GInstrumentMod.loc("protocol"));

    @Override
    public @NotNull Type<ProtocolPayload> type() {
        return TYPE;
    }

    static void register(final RegisterPayloadHandlersEvent event) {
        event.registrar(GIPacketHandler.PROTOCOL_VERSION)
            // Never sent, so neither side handles it. A null client handler would have to be
            // registered separately on the client, or NeoForge refuses to load.
            .playBidirectional(TYPE, StreamCodec.unit(INSTANCE), (payload, context) -> {}, (payload, context) -> {});
    }

}
