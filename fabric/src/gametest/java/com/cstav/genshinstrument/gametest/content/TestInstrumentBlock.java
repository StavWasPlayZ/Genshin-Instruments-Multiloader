package com.cstav.genshinstrument.gametest.content;

import com.cstav.genshinstrument.block.partial.AbstractInstrumentBlock;
import com.cstav.genshinstrument.block.partial.InstrumentBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.NotNull;

/**
 * A minimal block instrument for GameTests, since GI's own instruments are all items.
 * {@link #POWERED} only exists so tests can change the state without replacing the block.
 */
public class TestInstrumentBlock extends AbstractInstrumentBlock {

    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    private static final MapCodec<TestInstrumentBlock> CODEC = simpleCodec(TestInstrumentBlock::new);

    public TestInstrumentBlock(final Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(POWERED, false));
    }

    @Override
    protected @NotNull MapCodec<TestInstrumentBlock> codec() {
        return CODEC;
    }

    @Override
    protected void onInstrumentOpen(final ServerPlayer player) {}

    @Override
    public @NotNull InstrumentBlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return new InstrumentBlockEntity(GameTestContent.TEST_INSTRUMENT_BE, pos, state);
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(POWERED);
    }

}
