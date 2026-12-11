package com.cstav.genshinstrument.util;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.world.InteractionHand;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class InstrumentOpenStateTest {

    private static Tag encode(final InstrumentOpenState state) {
        return InstrumentOpenState.CODEC.encodeStart(NbtOps.INSTANCE, state).getOrThrow();
    }
    private static InstrumentOpenState decode(final Tag tag) {
        return InstrumentOpenState.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();
    }


    @Test
    void roundTrips() {
        for (final InstrumentOpenState state : new InstrumentOpenState[] {
            InstrumentOpenState.CLOSED,
            InstrumentOpenState.item(InteractionHand.MAIN_HAND),
            InstrumentOpenState.item(InteractionHand.OFF_HAND),
            InstrumentOpenState.block(new BlockPos(-3, 64, 1_000_000))
        }) {
            assertEquals(state, decode(encode(state)), state.toString());
        }
    }

    @Test
    void writesTheCurrentShape() {
        assertEquals(new CompoundTag(), encode(InstrumentOpenState.CLOSED));

        final CompoundTag item = new CompoundTag();
        item.putString("hand", "off_hand");
        assertEquals(item, encode(InstrumentOpenState.item(InteractionHand.OFF_HAND)));

        final CompoundTag block = new CompoundTag();
        block.putIntArray("block_pos", new int[] {1, 2, 3});
        assertEquals(block, encode(InstrumentOpenState.block(new BlockPos(1, 2, 3))));
    }

    @Test
    void stateIsOneOfItemBlockOrClosed() {
        assertFalse(InstrumentOpenState.CLOSED.isOpen());
        assertTrue(InstrumentOpenState.item(InteractionHand.MAIN_HAND).isItem());
        assertTrue(InstrumentOpenState.block(BlockPos.ZERO).isBlock());

        assertThrows(IllegalArgumentException.class, () ->
            new InstrumentOpenState(Optional.of(BlockPos.ZERO), Optional.of(InteractionHand.MAIN_HAND))
        );

        final CompoundTag both = new CompoundTag();
        both.putIntArray("block_pos", new int[] {1, 2, 3});
        both.putString("hand", "main_hand");
        assertTrue(InstrumentOpenState.CODEC.parse(NbtOps.INSTANCE, both).isError());
    }


    //#region Data from before 5.2

    private static CompoundTag legacy(final boolean open) {
        final CompoundTag tag = new CompoundTag();
        tag.putBoolean("InstrumentOpen", open);
        return tag;
    }

    @Test
    void readsLegacyItem() {
        final CompoundTag offHand = legacy(true);
        offHand.putBoolean("IsItem", true);
        offHand.putBoolean("IsOffhand", true);
        assertEquals(InstrumentOpenState.item(InteractionHand.OFF_HAND), decode(offHand));

        final CompoundTag mainHand = legacy(true);
        mainHand.putBoolean("IsItem", true);
        assertEquals(InstrumentOpenState.item(InteractionHand.MAIN_HAND), decode(mainHand));
    }

    @Test
    void readsLegacyBlockPosAsIntArray() {
        final CompoundTag tag = legacy(true);
        tag.putBoolean("IsItem", false);
        tag.put("BlockPos", NbtUtils.writeBlockPos(new BlockPos(4, -5, 6)));
        assertEquals(InstrumentOpenState.block(new BlockPos(4, -5, 6)), decode(tag));
    }

    /**
     * Saves before 1.20.5 wrote the block position as an {@code {X, Y, Z}} compound
     */
    @Test
    void readsLegacyBlockPosAsXYZCompound() {
        final CompoundTag pos = new CompoundTag();
        pos.putInt("X", 4);
        pos.putInt("Y", -5);
        pos.putInt("Z", 6);

        final CompoundTag tag = legacy(true);
        tag.put("BlockPos", pos);
        assertEquals(InstrumentOpenState.block(new BlockPos(4, -5, 6)), decode(tag));
    }

    @Test
    void legacyClosedOrIncompleteIsClosed() {
        // Closing only cleared the open flag, leaving the last instrument behind
        final CompoundTag closed = legacy(false);
        closed.putBoolean("IsItem", true);
        assertEquals(InstrumentOpenState.CLOSED, decode(closed));

        // An open block instrument without a position
        assertEquals(InstrumentOpenState.CLOSED, decode(legacy(true)));
    }

    //#endregion

}
