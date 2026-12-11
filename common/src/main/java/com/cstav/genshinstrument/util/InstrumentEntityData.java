package com.cstav.genshinstrument.util;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.NotifyInstrumentOpenPacket;
import com.cstav.genshinstrument.platform.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Reads and writes the {@link InstrumentOpenState} of players.
 *
 * @apiNote Clients get this state synced through {@link NotifyInstrumentOpenPacket}.
 */
public final class InstrumentEntityData {
    private InstrumentEntityData() {}

    /**
     * The id of the player attachment holding the {@link InstrumentOpenState}, on both loaders.
     * Kept from the Forge capability it replaces.
     */
    public static final ResourceLocation ATTACHMENT_ID = GInstrumentMod.loc("instrument_caps");

    /**
     * Keys of the untyped tag GI stored before 5.2.
     * @deprecated The open state is now an {@link InstrumentOpenState}
     */
    @Deprecated(forRemoval = true)
    @SuppressWarnings("unused")
    public static final String
        OPEN_TAG = "InstrumentOpen",
        IS_ITEM_TAG = "IsItem",
        BLOCK_POS_TAG = "BlockPos",
        HAND_TAG = "IsOffhand"
    ;


    public static InstrumentOpenState getOpenState(final Player player) {
        return Services.entityData().getOpenState(player);
    }
    public static void setOpenState(final Player player, final InstrumentOpenState state) {
        Services.entityData().setOpenState(player, state);
    }

    /**
     * @return A snapshot of the entity's {@link InstrumentOpenState}, encoded with {@link InstrumentOpenState#CODEC}.
     * Empty for entities other than players.
     * @deprecated The open state is no longer kept as a tag, so changing this one does nothing.
     * Use {@link #getOpenState} and {@link #setOpenState}.
     */
    @Deprecated(forRemoval = true)
    public static CompoundTag getModTag(final Entity entity) {
        if (!(entity instanceof Player player))
            return new CompoundTag();

        return (CompoundTag) InstrumentOpenState.CODEC.encodeStart(NbtOps.INSTANCE, getOpenState(player))
            .getOrThrow();
    }


    public static boolean isOpen(final Player player) {
        return getOpenState(player).isOpen();
    }
    /**
     * @return Whether the player has an item instrument open
     */
    public static boolean isItem(final Player player) {
        return getOpenState(player).isItem();
    }

    /**
     * The hand holding the instrument.
     * Present only when an {@link InstrumentEntityData#isItem item instrument} is open.
     */
    public static @Nullable InteractionHand getHand(final Player player) {
        return getOpenState(player).hand().orElse(null);
    }
    /**
     * The position of the instrument block.
     * Present only when a block instrument is open.
     */
    public static @Nullable BlockPos getBlockPos(final Player player) {
        return getOpenState(player).blockPos().orElse(null);
    }


    public static void setOpen(final Player player, final BlockPos pos) {
        setOpenState(player, InstrumentOpenState.block(pos));
    }
    public static void setOpen(final Player player, final InteractionHand hand) {
        setOpenState(player, InstrumentOpenState.item(hand));
    }

    public static void setClosed(final Player player) {
        setOpenState(player, InstrumentOpenState.CLOSED);
    }

}
