package com.cstav.genshinstrument.util;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;

import java.util.Locale;
import java.util.Optional;

/**
 * Which instrument a player has open, if any: an item instrument held in {@link #hand},
 * a block instrument at {@link #blockPos}, or neither when {@link #CLOSED closed}.
 * At most one of the two is present.
 *
 * @param blockPos The position of the open block instrument
 * @param hand The hand holding the open item instrument
 * @see InstrumentEntityData
 */
public record InstrumentOpenState(Optional<BlockPos> blockPos, Optional<InteractionHand> hand) {

    public static final InstrumentOpenState CLOSED = new InstrumentOpenState(Optional.empty(), Optional.empty());

    public InstrumentOpenState {
        if (blockPos.isPresent() && hand.isPresent())
            throw new IllegalArgumentException("An instrument can't be open both as an item and as a block");
    }

    public static InstrumentOpenState item(final InteractionHand hand) {
        return new InstrumentOpenState(Optional.empty(), Optional.of(hand));
    }
    public static InstrumentOpenState block(final BlockPos pos) {
        return new InstrumentOpenState(Optional.of(pos.immutable()), Optional.empty());
    }


    public boolean isOpen() {
        return isItem() || isBlock();
    }
    public boolean isItem() {
        return hand.isPresent();
    }
    public boolean isBlock() {
        return blockPos.isPresent();
    }


    //#region Codecs

    @SuppressWarnings("DataFlowIssue")
    private static final Codec<InteractionHand> HAND_CODEC = Codec.stringResolver(
        (hand) -> hand.name().toLowerCase(Locale.ROOT),
        (name) -> switch (name) {
            case "main_hand" -> InteractionHand.MAIN_HAND;
            case "off_hand" -> InteractionHand.OFF_HAND;
            default -> null;
        }
    );

    /**
     * The current shape: {@code {block_pos: [I; x, y, z]}}, {@code {hand: "off_hand"}},
     * or {@code {}} when closed
     */
    private static final Codec<InstrumentOpenState> CURRENT_CODEC = RecordCodecBuilder.<Pair<Optional<BlockPos>, Optional<InteractionHand>>>mapCodec(
        (instance) -> instance.group(
            BlockPos.CODEC.optionalFieldOf("block_pos").forGetter(Pair::getFirst),
            HAND_CODEC.optionalFieldOf("hand").forGetter(Pair::getSecond)
        ).apply(instance, Pair::of)
    ).flatXmap(
        (pair) -> (pair.getFirst().isPresent() && pair.getSecond().isPresent())
            ? DataResult.error(() -> "Instrument open state has both a block position and a hand")
            : DataResult.success(new InstrumentOpenState(pair.getFirst(), pair.getSecond())),
        (state) -> DataResult.success(Pair.of(state.blockPos, state.hand))
    ).codec();

    /**
     * Saves before 1.20.5 wrote the block position as an {@code {X, Y, Z}} compound
     */
    private static final Codec<BlockPos> LEGACY_XYZ_POS_CODEC = RecordCodecBuilder.create((instance) -> instance.group(
        Codec.INT.fieldOf("X").forGetter(BlockPos::getX),
        Codec.INT.fieldOf("Y").forGetter(BlockPos::getY),
        Codec.INT.fieldOf("Z").forGetter(BlockPos::getZ)
    ).apply(instance, BlockPos::new));

    /**
     * The untyped CompoundTag GI stored before 5.2:
     * {@code InstrumentOpen}, {@code IsItem}, {@code IsOffhand} and {@code BlockPos}.
     * Decodes only, and only when {@code InstrumentOpen} is present.
     */
    private static final Codec<InstrumentOpenState> LEGACY_CODEC = RecordCodecBuilder.create(
        (instance) -> instance.group(
            Codec.BOOL.fieldOf("InstrumentOpen").forGetter(InstrumentOpenState::isOpen),
            Codec.BOOL.optionalFieldOf("IsItem", false).forGetter(InstrumentOpenState::isItem),
            Codec.BOOL.optionalFieldOf("IsOffhand", false).forGetter((state) -> false),
            Codec.withAlternative(BlockPos.CODEC, LEGACY_XYZ_POS_CODEC).optionalFieldOf("BlockPos")
                .forGetter(InstrumentOpenState::blockPos)
        ).apply(instance, InstrumentOpenState::fromLegacy)
    );

    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    private static InstrumentOpenState fromLegacy(final boolean open, final boolean isItem, final boolean isOffhand,
                                                  final Optional<BlockPos> pos) {
        if (!open)
            return CLOSED;
        if (isItem)
            return item(isOffhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);

        // An open block instrument without a position was closed by the next server tick anyway
        return pos.map(InstrumentOpenState::block).orElse(CLOSED);
    }

    /**
     * Writes the current shape. Reads it, as well as GI's untyped data from before 5.2.
     */
    public static final Codec<InstrumentOpenState> CODEC = Codec.of(
        CURRENT_CODEC,
        Codec.withAlternative(LEGACY_CODEC, CURRENT_CODEC)
    );

    //#endregion

}
