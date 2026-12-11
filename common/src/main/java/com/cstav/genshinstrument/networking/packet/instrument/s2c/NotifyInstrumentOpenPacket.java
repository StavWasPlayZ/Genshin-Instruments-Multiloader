package com.cstav.genshinstrument.networking.packet.instrument.s2c;

import com.cstav.genshinstrument.event.InstrumentOpenStateChangedEvent;
import com.cstav.genshinstrument.event.InstrumentOpenStateChangedEvent.InstrumentOpenStateChangedEventArgs;
import com.cstav.genshinstrument.networking.IModPacket;
import com.cstav.genshinstrument.util.ClientBridge;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;
import java.util.UUID;

/**
 * A S2C packet to update the {@link com.cstav.genshinstrument.util.InstrumentOpenState}
 * of a player
 */
public class NotifyInstrumentOpenPacket implements IModPacket {

    private final UUID playerUUID;
    private final boolean isOpen;
    private final Optional<BlockPos> pos;
    private final Optional<InteractionHand> hand;

    /**
     * Constructs packet notifying of a closed instrument
     */
    public NotifyInstrumentOpenPacket(UUID playerUUID) {
        this.playerUUID = playerUUID;

        this.isOpen = false;
        this.pos = Optional.empty();
        this.hand = Optional.empty();
    }
    /**
     * Constructs a {@link NotifyInstrumentOpenPacket} that notifies of an open state
     * with an optional instrument block position.
     */
    public NotifyInstrumentOpenPacket(UUID playerUUID, BlockPos pos) {
        this.playerUUID = playerUUID;

        this.isOpen = true;
        this.pos = Optional.of(pos);
        this.hand = Optional.empty();
    }
    /**
     * Constructs packet notifying of an open item instrument
     * at the specified hand
     */
    public NotifyInstrumentOpenPacket(UUID playerUUID, InteractionHand hand) {
        this.playerUUID = playerUUID;

        this.isOpen = true;
        this.pos = Optional.empty();
        this.hand = Optional.of(hand);
    }
    
    public NotifyInstrumentOpenPacket(final FriendlyByteBuf buf) {
        playerUUID = buf.readUUID();
        isOpen = buf.readBoolean();
        pos = buf.readOptional(BlockPos.STREAM_CODEC);
        hand = buf.readOptional((fbb) -> fbb.readEnum(InteractionHand.class));
    }
    
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeUUID(playerUUID);
        buf.writeBoolean(isOpen);
        buf.writeOptional(pos, BlockPos.STREAM_CODEC);
        buf.writeOptional(hand, FriendlyByteBuf::writeEnum);
    }


    @Override
    @SuppressWarnings("resource")
    public void handle(Player player) {
        final Player _player = ClientBridge.get().level().getPlayerByUUID(playerUUID);
        // Open states go to the whole level, including clients not tracking this player.
        // They get the state once they start tracking - see ServerEvents#onStartTracking.
        if (_player == null)
            return;

        if (isOpen) {

            if (pos.isPresent()) { // is block instrument
                InstrumentEntityData.setOpen(_player, pos.get());
            } else { // is item instrument
                //noinspection OptionalGetWithoutIsPresent
                InstrumentEntityData.setOpen(_player, hand.get());
            }

        } else {
            InstrumentEntityData.setClosed(_player);
        }

        InstrumentOpenStateChangedEvent.EVENT.invoker().onOpenStateChanged(
            new InstrumentOpenStateChangedEventArgs(isOpen, _player, pos, hand)
        );
    }
    
}
