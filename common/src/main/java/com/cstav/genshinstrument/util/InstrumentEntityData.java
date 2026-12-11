package com.cstav.genshinstrument.util;

import com.cstav.genshinstrument.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public final class InstrumentEntityData {
    private InstrumentEntityData() {}

    public static final String
        OPEN_TAG = "InstrumentOpen",
        IS_ITEM_TAG = "IsItem",
        BLOCK_POS_TAG = "BlockPos",
        HAND_TAG = "IsOffhand"
    ;


    public static CompoundTag getModTag(final Entity entity) {
        return Services.entityData().getModTag(entity);
    }


    public static boolean isOpen(final Player player) {
        return getModTag(player).getBooleanOr(OPEN_TAG, false);
    }
    public static boolean isItem(final Player player) {
        return getModTag(player).getBooleanOr(IS_ITEM_TAG, false);
    }

    /**
     * The hand holding the instrument.
     * Present only for when {@link InstrumentEntityData#isItem not an item}.
     */
    public static InteractionHand getHand(final Player player) {
        return getModTag(player).getBooleanOr(HAND_TAG, false)
            ? InteractionHand.OFF_HAND
            : InteractionHand.MAIN_HAND;
    }
    /**
     * The position of the instrument block.
     * Present only for when {@link InstrumentEntityData#isItem is an item}.
     */
    public static @Nullable BlockPos getBlockPos(final Player player) {
        final CompoundTag modTag = getModTag(player);

        // Saves before 1.20.5 wrote the position as an {X, Y, Z} compound
        if (modTag.get(BLOCK_POS_TAG) instanceof CompoundTag posTag)
            return readLegacyBlockPos(posTag);

        return modTag.read(BLOCK_POS_TAG, BlockPos.CODEC).orElse(null);
    }
    private static @Nullable BlockPos readLegacyBlockPos(final CompoundTag posTag) {
        if (posTag.isEmpty())
            return null;

        return new BlockPos(
            posTag.getIntOr("X", 0),
            posTag.getIntOr("Y", 0),
            posTag.getIntOr("Z", 0)
        );
    }


    public static void setOpen(final Player player, final BlockPos pos) {
        final CompoundTag modTag = getModTag(player);
        modTag.putBoolean(OPEN_TAG, true);

        modTag.store(BLOCK_POS_TAG, BlockPos.CODEC, pos);
        modTag.putBoolean(IS_ITEM_TAG, false);
    }
    public static void setOpen(final Player player, final InteractionHand hand) {
        final CompoundTag modTag = getModTag(player);
        modTag.putBoolean(OPEN_TAG, true);

        modTag.putBoolean(IS_ITEM_TAG, true);
        modTag.putBoolean(HAND_TAG, hand == InteractionHand.OFF_HAND);
    }

    public static void setClosed(final Player player) {
        getModTag(player).putBoolean(OPEN_TAG, false);
    }

}
