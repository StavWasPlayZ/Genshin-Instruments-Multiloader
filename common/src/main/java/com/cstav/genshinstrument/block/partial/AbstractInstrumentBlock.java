package com.cstav.genshinstrument.block.partial;

import com.cstav.genshinstrument.networking.packet.instrument.util.InstrumentPacketUtil;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.NotNull;

public abstract class AbstractInstrumentBlock extends BaseEntityBlock {

    public AbstractInstrumentBlock(Properties pProperties) {
        super(pProperties);
    }


    // Abstract implementations

    /**
     * A server-side event fired when the player has interacted with the instrument.
     * It should send a packet to the given player for opening this instrument's screen.
     */
    protected abstract void onInstrumentOpen(final ServerPlayer player);
    @Override
    public abstract InstrumentBlockEntity newBlockEntity(@NotNull BlockPos pPos, @NotNull BlockState pState);


    @Override
    @SuppressWarnings("deprecation") // No replacement to override on 1.20.1
    public @NotNull InteractionResult use(@NotNull BlockState pState,
                                          Level pLevel,
                                          @NotNull BlockPos pPos,
                                          @NotNull Player pPlayer,
                                          @NotNull InteractionHand pHand,
                                          @NotNull BlockHitResult pHit) {
        if (pLevel.isClientSide)
            return InteractionResult.CONSUME;


        final BlockEntity be = pLevel.getBlockEntity(pPos);
        if (!(be instanceof InstrumentBlockEntity))
            return InteractionResult.FAIL;

        if (InstrumentPacketUtil.sendOpenPacket((ServerPlayer)pPlayer, this::onInstrumentOpen, pPos)) {
            ((InstrumentBlockEntity)be).users.add(pPlayer.getUUID());
            return InteractionResult.SUCCESS;
        }

        return InteractionResult.FAIL;
    }


    @Override
    @SuppressWarnings("deprecation") // No replacement to override on 1.20.1
    public void onRemove(@NotNull BlockState pState, @NotNull Level pLevel, @NotNull BlockPos pPos, @NotNull BlockState pNewState, boolean pMovedByPiston) {
        if (!pLevel.isClientSide && !pState.is(pNewState.getBlock())) {
            closeForPlayersUsing(pLevel, pPos);
        }

        super.onRemove(pState, pLevel, pPos, pNewState, pMovedByPiston);
    }

    /**
     * Closes this instrument for every player in {@code level} who currently has the
     * block at {@code pos} open
     */
    private static void closeForPlayersUsing(final Level level, final BlockPos pos) {
        for (final Player player : level.players()) {
            if (InstrumentEntityData.isOpen(player)
                && !InstrumentEntityData.isItem(player)
                && pos.equals(InstrumentEntityData.getBlockPos(player))
            ) {
                InstrumentPacketUtil.setInstrumentClosed((ServerPlayer) player);
            }
        }
    }

}
