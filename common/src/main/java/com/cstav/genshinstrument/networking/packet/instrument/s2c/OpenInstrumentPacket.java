package com.cstav.genshinstrument.networking.packet.instrument.s2c;

import com.cstav.genshinstrument.networking.IModPacket;
import com.cstav.genshinstrument.util.ClientBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public class OpenInstrumentPacket implements IModPacket {

    private final Identifier instrumentType;
    public OpenInstrumentPacket(final Identifier instrumentScreen) {
        this.instrumentType = instrumentScreen;
    }

    public OpenInstrumentPacket(FriendlyByteBuf buf) {
        instrumentType = buf.readIdentifier();
    }

    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeIdentifier(instrumentType);
    }


    @Override
    public void handle(Player player) {
        ClientBridge.get().openInstrumentScreen(instrumentType);
    }
}