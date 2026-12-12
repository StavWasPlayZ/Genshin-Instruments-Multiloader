package com.cstav.genshinstrument.block.partial;

import com.cstav.genshinstrument.networking.packet.instrument.util.InstrumentPacketUtil;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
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
    protected @NotNull InteractionResult useWithoutItem(@NotNull BlockState pState,
                                                        Level pLevel,
                                                        @NotNull BlockPos pPos,
                                                        @NotNull Player pPlayer,
                                                        @NotNull BlockHitResult pHitResult) {
        if (pLevel.isClientSide())
            return InteractionResult.CONSUME;


        final BlockEntity be = pLevel.getBlockEntity(pPos);
        if (!(be instanceof InstrumentBlockEntity))
            return InteractionResult.FAIL;

        // The client only consumes the click, so the server swings the hand for everyone
        return InstrumentPacketUtil.sendOpenPacket((ServerPlayer)pPlayer, this::onInstrumentOpen, pPos)
            ? InteractionResult.SUCCESS_SERVER
            : InteractionResult.FAIL;
    }


    /**
     * Closes this instrument for every player in {@code level} who currently has the
     * block at {@code pos} open.
     *
     * @apiNote Called by {@link InstrumentBlockEntity#preRemoveSideEffects} when the block is replaced by another.
     */
    static void closeForPlayersUsing(final Level level, final BlockPos pos) {
        for (final Player player : level.players()) {
            if (InstrumentEntityData.getOpenState(player).blockPos().filter(pos::equals).isPresent()) {
                InstrumentPacketUtil.setInstrumentClosed((ServerPlayer) player);
            }
        }
    }

}
