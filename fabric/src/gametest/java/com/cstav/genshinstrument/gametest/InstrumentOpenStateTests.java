package com.cstav.genshinstrument.gametest;

import com.cstav.genshinstrument.event.StartTrackingEntityEvent;
import com.cstav.genshinstrument.item.GIItems;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.NotifyInstrumentOpenPacket;
import com.cstav.genshinstrument.networking.packet.instrument.util.InstrumentPacketUtil;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side system tests for the instrument open state: opening, the abrupt closes in
 * {@code ServerEvents}, closing on logout, and the open-state push on start tracking.
 * Mock players are real {@link ServerPlayer}s on an in-memory connection.
 */
public class InstrumentOpenStateTests implements FabricGameTest {

    /** "tracker->target" pairs seen by {@link StartTrackingEntityEvent} */
    private static final Set<String> TRACKING_PAIRS = ConcurrentHashMap.newKeySet();

    static {
        StartTrackingEntityEvent.EVENT.register((args) ->
            TRACKING_PAIRS.add(args.tracker().getUUID() + "->" + args.target().getUUID())
        );
    }


    //#region Helpers

    private static ServerPlayer player(final GameTestHelper helper, final double x, final double z) {
        final ServerPlayer player = helper.makeMockServerPlayerInLevel();
        moveTo(helper, player, x, z);
        return player;
    }

    private static void moveTo(final GameTestHelper helper, final ServerPlayer player, final double x, final double z) {
        final Vec3 pos = helper.absoluteVec(new Vec3(x, 2, z));
        player.teleportTo(helper.getLevel(), pos.x, pos.y, pos.z, 0, 0);
    }

    private static void openItem(final ServerPlayer player, final Item item, final InteractionHand hand) {
        player.setItemInHand(hand, new ItemStack(item));
        item.use(player.level(), player, hand);
    }

    private static void logout(final ServerPlayer player) {
        player.connection.onDisconnect(Component.literal("gametest done"));
    }

    private static void check(final boolean condition, final String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    /**
     * 1.20.1's mock players have a {@link Connection} without a channel, so everything sent to
     * them waits in its packet queue. Drains and returns that queue's packets.
     */
    private static List<Packet<?>> drainSentPackets(final ServerPlayer player) {
        final Connection connection = fieldOfType(ServerGamePacketListenerImpl.class, Connection.class, player.connection);
        final Queue<?> queue = fieldOfType(Connection.class, Queue.class, connection);

        final List<Packet<?>> packets = new ArrayList<>();
        Object holder;
        while ((holder = queue.poll()) != null) {
            packets.add(fieldOfType(holder.getClass(), Packet.class, holder));
        }
        return packets;
    }

    private static <T> T fieldOfType(final Class<?> owner, final Class<T> type, final Object instance) {
        try {
            for (final Field field : owner.getDeclaredFields()) {
                if (type.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    return type.cast(field.get(instance));
                }
            }
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException(e);
        }
        throw new IllegalStateException("No " + type.getSimpleName() + " field in " + owner.getSimpleName());
    }

    /**
     * @return Whether {@code receiver} was sent a {@link NotifyInstrumentOpenPacket} saying
     * {@code subject} is open. Consumes the receiver's sent packets.
     */
    private static boolean receivedOpenNotify(final ServerPlayer receiver, final UUID subject) {
        return indexOfOpenNotify(drainSentPackets(receiver), subject, true) != -1;
    }

    /**
     * @return The index of the first {@link NotifyInstrumentOpenPacket} in {@code packets} saying
     * {@code subject}'s open state is {@code isOpen}, or -1 if there is none
     */
    private static int indexOfOpenNotify(final List<Packet<?>> packets, final UUID subject, final boolean isOpen) {
        // GI's channel id scheme: <namespace>:<packet class simple name, lowercased>
        final ResourceLocation id = new ResourceLocation("genshinstrument", "notifyinstrumentopenpacket");
        for (int i = 0; i < packets.size(); i++) {
            if (packets.get(i) instanceof ClientboundCustomPayloadPacket payload && payload.getIdentifier().equals(id)) {
                final FriendlyByteBuf buf = new FriendlyByteBuf(payload.getData().copy());
                if (buf.readUUID().equals(subject) && (buf.readBoolean() == isOpen))
                    return i;
            }
        }
        return -1;
    }

    /**
     * @return The index of the first packet in {@code packets} removing the entity {@code entityId}
     * from the client, or -1 if there is none
     */
    private static int indexOfRemoval(final List<Packet<?>> packets, final int entityId) {
        for (int i = 0; i < packets.size(); i++) {
            if (packets.get(i) instanceof ClientboundRemoveEntitiesPacket removal && removal.getEntityIds().contains(entityId))
                return i;
        }
        return -1;
    }

    //#endregion


    @GameTest(template = EMPTY_STRUCTURE)
    public void itemOpenSetsState(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.WINDSONG_LYRE.get(), InteractionHand.MAIN_HAND);

        check(InstrumentEntityData.isOpen(player), "lyre not open after use");
        check(InstrumentEntityData.isItem(player), "lyre not recorded as an item");
        check(InstrumentEntityData.getHand(player) == InteractionHand.MAIN_HAND, "wrong hand");

        logout(player);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void itemStaysOpenWhileHeld(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.FLORAL_ZITHER.get(), InteractionHand.MAIN_HAND);

        helper.runAfterDelay(20, () -> {
            check(InstrumentEntityData.isOpen(player), "zither closed while still held");
            logout(player);
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void itemClosesWhenRemovedFromHand(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.GLORIOUS_DRUM.get(), InteractionHand.MAIN_HAND);
        check(InstrumentEntityData.isOpen(player), "drum not open after use");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        helper.succeedWhen(() -> {
            check(!InstrumentEntityData.isOpen(player), "drum still open after leaving the hand");
            logout(player);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void offhandItemTracksOffhand(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.UKULELE.get(), InteractionHand.OFF_HAND);
        check(InstrumentEntityData.getHand(player) == InteractionHand.OFF_HAND, "wrong hand");

        // Emptying the other hand must not close it
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.runAfterDelay(5, () -> {
            check(InstrumentEntityData.isOpen(player), "closed by emptying the main hand");

            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            helper.runAfterDelay(5, () -> {
                check(!InstrumentEntityData.isOpen(player), "still open after the off hand was emptied");
                logout(player);
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void blockInstrumentClosesWhenTooFar(final GameTestHelper helper) {
        // GI has no block instruments of its own (EMI does), so open one at a bare position:
        // the distance check only reads the stored position.
        final BlockPos blockPos = helper.absolutePos(new BlockPos(1, 2, 1));
        final ServerPlayer player = player(helper, 1.5, 4.5); // ~3 blocks from the block's centre

        InstrumentPacketUtil.sendOpenPacket(player, (p) -> {}, blockPos);
        check(InstrumentEntityData.isOpen(player) && !InstrumentEntityData.isItem(player),
            "block instrument not open");
        check(blockPos.equals(InstrumentEntityData.getBlockPos(player)), "wrong block position stored");

        helper.runAfterDelay(5, () -> {
            check(InstrumentEntityData.isOpen(player), "closed within 6 blocks");

            moveTo(helper, player, 1.5, 8.5); // 7 blocks away
            helper.runAfterDelay(5, () -> {
                check(!InstrumentEntityData.isOpen(player), "still open 7 blocks away");
                logout(player);
                helper.succeed();
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void closesOnLogout(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.NIGHTWIND_HORN.get(), InteractionHand.MAIN_HAND);
        check(InstrumentEntityData.isOpen(player), "horn not open after use");

        logout(player);
        check(!InstrumentEntityData.isOpen(player), "still open after logout");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void logoutNotifiesOthersBeforeRemoval(final GameTestHelper helper) {
        final ServerPlayer a = player(helper, 1, 1);
        final ServerPlayer b = player(helper, 2, 2);
        openItem(a, GIItems.NIGHTWIND_HORN.get(), InteractionHand.MAIN_HAND);

        helper.succeedWhen(() -> {
            check(TRACKING_PAIRS.contains(b.getUUID() + "->" + a.getUUID()), "B never started tracking A");
            drainSentPackets(b);
            logout(a);

            // Clients release A's held notes when told its instrument closed, which needs A's entity
            final List<Packet<?>> packets = drainSentPackets(b);
            final int closed = indexOfOpenNotify(packets, a.getUUID(), false);
            final int removed = indexOfRemoval(packets, a.getId());
            check(closed != -1, "B was not told A's instrument closed");
            check(removed != -1, "B was not told to remove A");
            check(closed < removed, "B was told A's instrument closed only after removing A");
            logout(b);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void startTrackingEventFires(final GameTestHelper helper) {
        final ServerPlayer a = player(helper, 1, 1);
        final ServerPlayer b = player(helper, 2, 2);

        helper.succeedWhen(() -> {
            check(TRACKING_PAIRS.contains(b.getUUID() + "->" + a.getUUID()), "B never started tracking A");
            check(TRACKING_PAIRS.contains(a.getUUID() + "->" + b.getUUID()), "A never started tracking B");
            logout(a);
            logout(b);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void startTrackingPushesOpenState(final GameTestHelper helper) {
        final ServerPlayer a = player(helper, 1, 1);
        openItem(a, GIItems.VINTAGE_LYRE.get(), InteractionHand.MAIN_HAND);

        // B joins after A opened, so the open broadcast never reached it -
        // only the start-tracking push can tell it.
        final ServerPlayer b = player(helper, 2, 2);

        helper.succeedWhen(() -> {
            check(TRACKING_PAIRS.contains(b.getUUID() + "->" + a.getUUID()), "B never started tracking A");
            check(receivedOpenNotify(b, a.getUUID()), "B was not told A's instrument is open");
            logout(a);
            logout(b);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void startTrackingSkipsClosedPlayers(final GameTestHelper helper) {
        final ServerPlayer a = player(helper, 1, 1);
        final ServerPlayer b = player(helper, 2, 2);

        helper.succeedWhen(() -> {
            check(TRACKING_PAIRS.contains(b.getUUID() + "->" + a.getUUID()), "B never started tracking A");
            check(!receivedOpenNotify(b, a.getUUID()), "B was told closed A is open");
            logout(a);
            logout(b);
        });
    }

}
