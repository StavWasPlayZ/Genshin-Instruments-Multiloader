package com.cstav.genshinstrument.item;

import com.cstav.genshinstrument.networking.OpenInstrumentPacketSender;
import com.cstav.genshinstrument.networking.packet.instrument.util.InstrumentPacketUtil;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * An item responsible for opening an {@code InstrumentScreen}.
 */
public class InstrumentItem extends Item {

    protected final OpenInstrumentPacketSender onOpenRequest;
    /**
     * @param onOpenRequest A server-side event fired when the player has requested to interact
     * with the instrument.
     * It should send a packet to the given player for opening this instrument's screen.
     * @param properties The properties of this instrument item, with its {@link Properties#setId id} set.
     * {@link Properties#stacksTo stack size} will always be set to 1.
     */
    public InstrumentItem(final OpenInstrumentPacketSender onOpenRequest, final Properties properties) {
        super(properties.stacksTo(1));
        this.onOpenRequest = onOpenRequest;
    }
    /**
     * Opens the instrument screen with the same id as this item
     * @param properties The properties of this instrument item, with its {@link Properties#setId id} set.
     * {@link Properties#stacksTo stack size} will always be set to 1.
     */
    public InstrumentItem(final Properties properties) {
        super(properties.stacksTo(1));
        this.onOpenRequest = (player) -> InstrumentPacketUtil.sendOpenPacket(
            player, BuiltInRegistries.ITEM.getKey(this)
        );
    }
    

    @Override
    public @NotNull InteractionResult use(@NotNull Level pLevel, @NotNull Player pPlayer, @NotNull InteractionHand pUsedHand) {
        if (pLevel.isClientSide())
            return InteractionResult.SUCCESS;

        return InstrumentPacketUtil.sendOpenPacket((ServerPlayer)pPlayer, pUsedHand, onOpenRequest)
            ? InteractionResult.SUCCESS
            : InteractionResult.FAIL;
    }
}
