package com.cstav.genshinstrument.event;

import com.cstav.genshinstrument.item.InstrumentItem;
import com.cstav.genshinstrument.networking.GIPacketHandler;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.NotifyInstrumentOpenPacket;
import com.cstav.genshinstrument.networking.packet.instrument.util.InstrumentPacketUtil;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import dev.architectury.event.EventResult;
import dev.architectury.event.events.common.EntityEvent;
import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.event.events.common.TickEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;

public abstract class ServerEvents {
    private static final int MAX_BLOCK_INSTRUMENT_DIST = 6;

    public static void register() {
        TickEvent.SERVER_LEVEL_PRE.register(ServerEvents::onServerTick);
        PlayerEvent.PLAYER_QUIT.register(ServerEvents::onPlayerLeave);
        EntityEvent.ADD.register((entity, level) -> {
            if (!level.isClientSide)
                onEntityLoad(entity);
            return EventResult.pass();
        });
    }

    /**
     * Called at the start of each server-side level tick.
     */
    public static void onServerTick(final Level level) {
        level.players().forEach((player) -> {
            if (shouldAbruptlyClose(player))
                InstrumentPacketUtil.setInstrumentClosed((ServerPlayer) player);
        });
    }

    /**
     * Called when a player disconnects.
     */
    public static void onPlayerLeave(final ServerPlayer player) {
        InstrumentPacketUtil.setInstrumentClosed(player);
    }


    private static boolean shouldAbruptlyClose(final Player player) {
        if (!InstrumentEntityData.isOpen(player))
            return false;

        if (InstrumentEntityData.isItem(player)) {
            // Close instrument item if it is no longer in their hands
            final InteractionHand hand = InstrumentEntityData.getHand(player);
            if (hand == null)
                return true;

            final ItemStack handItem = player.getItemInHand(hand);
            // This is done like so because there is no event (that I know of) for when an item is moved/removed
            return !(handItem.getItem() instanceof InstrumentItem);
        } else {
            // Close an instrument block if the player is too far away
            final BlockPos pos = InstrumentEntityData.getBlockPos(player);
            if (pos == null)
                return true;

            return !pos.closerToCenterThan(player.position(), MAX_BLOCK_INSTRUMENT_DIST);
        }
    }

    //#region Sync the open state of players

    // This event covers both world joining and dimension traversal
    /**
     * Called when an entity is added to a server level.
     */
    public static void onEntityLoad(final Entity entity) {
        if (!(entity instanceof ServerPlayer player))
            return;

        notifyOpenStateToPlayers(player);
    }

    @SuppressWarnings("resource")
    private static void notifyOpenStateToPlayers(final ServerPlayer target) {
        final Level level = target.level();

        level.players().forEach((player) -> {
            if (player.equals(target))
                return;

            if (InstrumentEntityData.isOpen(player))
                notifyOpenStateToPlayer(player, target);
        });
    }

    private static void notifyOpenStateToPlayer(final Player player, final ServerPlayer target) {
        final NotifyInstrumentOpenPacket packet;

        if (InstrumentEntityData.isItem(player)) {
            packet = new NotifyInstrumentOpenPacket(
                player.getUUID(),
                InstrumentEntityData.getHand(player)
            );
        } else {
            final BlockPos pos = InstrumentEntityData.getBlockPos(player);
            if (pos == null)
                return;

            packet = new NotifyInstrumentOpenPacket(player.getUUID(), pos);
        }

        GIPacketHandler.sendToClient(packet, target);
    }

    //#endregion

}