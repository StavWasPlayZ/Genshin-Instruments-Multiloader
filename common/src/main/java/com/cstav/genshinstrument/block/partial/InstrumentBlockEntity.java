package com.cstav.genshinstrument.block.partial;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

public class InstrumentBlockEntity extends BlockEntity {

    public InstrumentBlockEntity(BlockEntityType<?> pType, BlockPos pPos, BlockState pBlockState) {
        super(pType, pPos, pBlockState);
    }

    // Vanilla calls this on the server when the block is replaced by a different one;
    // block removal no longer reaches the block itself (1.21.5 removed onRemove).
    @Override
    public void preRemoveSideEffects(@NotNull BlockPos pos, @NotNull BlockState state) {
        super.preRemoveSideEffects(pos, state);

        if (level != null) {
            AbstractInstrumentBlock.closeForPlayersUsing(level, pos);
        }
    }

    // // NOTE: For testing purposes
    // public InstrumentBlockEntity(BlockPos pPos, BlockState pBlockState) {
    //     super(ModBlockEntities.INSTRUMENT_BE, pPos, pBlockState);
    // }

}