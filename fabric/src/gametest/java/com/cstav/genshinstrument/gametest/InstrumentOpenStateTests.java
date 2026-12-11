package com.cstav.genshinstrument.gametest;

import com.cstav.genshinstrument.event.InstrumentOpenStateChangedEvent;
import com.cstav.genshinstrument.event.InstrumentOpenStateChangedEvent.InstrumentOpenStateChangedEventArgs;
import com.cstav.genshinstrument.event.StartTrackingEntityEvent;
import com.cstav.genshinstrument.event.ServerEvents;
import com.cstav.genshinstrument.gametest.content.GameTestContent;
import com.cstav.genshinstrument.gametest.content.TestInstrumentBlock;
import com.cstav.genshinstrument.item.GIItems;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.NotifyInstrumentOpenPacket;
import com.cstav.genshinstrument.networking.packet.instrument.util.InstrumentPacketUtil;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import com.cstav.genshinstrument.util.InstrumentOpenState;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import dev.architectury.impl.NetworkAggregator.BufCustomPacketPayload;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Server-side system tests for the instrument open state: opening, the abrupt closes in
 * {@link ServerEvents}, closing on logout, the open-state push on start tracking,
 * closing when a block instrument is removed, and saving the state.
 * Mock players are real {@link ServerPlayer}s on an in-memory connection.
 */
@SuppressWarnings({"unused", "UnstableApiUsage"})
public class InstrumentOpenStateTests {

    /** "tracker->target" pairs seen by {@link StartTrackingEntityEvent} */
    private static final Set<String> TRACKING_PAIRS = ConcurrentHashMap.newKeySet();

    /** Closing {@link InstrumentOpenStateChangedEvent}s fired for block instruments */
    private static final List<InstrumentOpenStateChangedEventArgs> BLOCK_CLOSES = new CopyOnWriteArrayList<>();

    static {
        StartTrackingEntityEvent.EVENT.register((args) ->
            TRACKING_PAIRS.add(args.tracker().getUUID() + "->" + args.target().getUUID())
        );
        InstrumentOpenStateChangedEvent.EVENT.register((args) -> {
            if (!args.isOpen() && args.pos().isPresent()) {
                BLOCK_CLOSES.add(args);
            }
        });
    }


    //#region Helpers

    @SuppressWarnings("removal") // Vanilla offers no replacement that spawns the player in the level
    private static ServerPlayer player(final GameTestHelper helper, final double x, final double z) {
        final ServerPlayer player = helper.makeMockServerPlayerInLevel();
        moveTo(helper, player, x, z);
        sendChunks(helper, player);
        return player;
    }

    /**
     * Players only track entities in chunks they were sent. Sending runs on the connection's
     * tick, which mock players' connections never get, and tracking is only rechecked as players
     * move, which mock players never do.
     * <p>
     * Sends the nearest chunks right away, acknowledging each batch like a client would,
     * then rechecks tracking as a client's movement would.
     */
    private static void sendChunks(final GameTestHelper helper, final ServerPlayer player) {
        final ServerChunkCache chunkSource = helper.getLevel().getChunkSource();
        final PlayerChunkSender chunkSender = player.connection.chunkSender;

        // Picks up the chunks around the player's new position
        chunkSource.move(player);

        for (int i = 0; i < 4; i++) {
            chunkSender.onChunkBatchReceivedByClient(PlayerChunkSender.MAX_CHUNKS_PER_TICK);
            chunkSender.sendNextChunks(player);
        }

        chunkSource.move(player);
    }

    private static void moveTo(final GameTestHelper helper, final ServerPlayer player, final double x, final double z) {
        final Vec3 pos = helper.absoluteVec(new Vec3(x, 2, z));
        player.teleportTo(helper.getLevel(), pos.x, pos.y, pos.z, Set.of(), 0, 0, true);
    }

    private static InteractionResult openItem(final ServerPlayer player, final Item item, final InteractionHand hand) {
        player.setItemInHand(hand, new ItemStack(item));
        return item.use(player.level(), player, hand);
    }

    /**
     * Places a {@link TestInstrumentBlock} at the relative {@code pos}
     * @return The block's absolute position
     */
    private static BlockPos placeBlockInstrument(final GameTestHelper helper, final BlockPos pos) {
        helper.setBlock(pos, GameTestContent.TEST_INSTRUMENT);
        return helper.absolutePos(pos);
    }

    private static InteractionResult openBlock(final GameTestHelper helper, final ServerPlayer player,
                                               final BlockPos absolutePos) {
        return helper.getLevel().getBlockState(absolutePos).useWithoutItem(
            helper.getLevel(), player,
            new BlockHitResult(Vec3.atCenterOf(absolutePos), Direction.UP, absolutePos, false)
        );
    }

    private static long blockClosesOf(final ServerPlayer player, final BlockPos absolutePos) {
        return BLOCK_CLOSES.stream()
            .filter((args) -> args.player() == player && args.pos().orElseThrow().equals(absolutePos))
            .count();
    }

    private static final String OLD_FABRIC_DATA_KEY = "genshinstrument:instrument_caps";

    /**
     * @return The saved {@link InstrumentOpenState} in a player's saved NBT
     */
    private static CompoundTag savedOpenState(final CompoundTag playerData) {
        return playerData.getCompoundOrEmpty(AttachmentTarget.NBT_ATTACHMENT_KEY)
            .getCompoundOrEmpty(InstrumentEntityData.ATTACHMENT_ID.toString());
    }

    private static CompoundTag save(final ServerPlayer player) {
        final TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, player.registryAccess());
        player.saveWithoutId(output);
        return output.buildResult();
    }
    private static void load(final ServerPlayer player, final CompoundTag data) {
        player.load(TagValueInput.create(ProblemReporter.DISCARDING, player.registryAccess(), data));
    }

    private static void logout(final ServerPlayer player) {
        player.connection.onDisconnect(new DisconnectionDetails(Component.literal("gametest done")));
    }

    /**
     * @return Whether {@code result} succeeded and swings the hand from {@code swingSource}
     */
    private static boolean swingsFrom(final InteractionResult result, final InteractionResult.SwingSource swingSource) {
        return (result instanceof InteractionResult.Success success) && (success.swingSource() == swingSource);
    }

    private static void check(final GameTestHelper helper, final boolean condition, final String message) {
        if (!condition) {
            throw helper.assertionException(Component.literal(message));
        }
    }

    /**
     * Mock players' {@link Connection} sits on an {@link EmbeddedChannel} with no encoder,
     * so everything sent to them waits, unencoded, in its outbound buffer.
     * Drains and returns that buffer's packets.
     */
    private static List<Packet<?>> drainSentPackets(final ServerPlayer player) {
        final Connection connection = fieldOfType(ServerCommonPacketListenerImpl.class, Connection.class, player.connection);
        final EmbeddedChannel channel = (EmbeddedChannel) fieldOfType(Connection.class, Channel.class, connection);

        final List<Packet<?>> packets = new ArrayList<>();
        Object message;
        while ((message = channel.readOutbound()) != null) {
            if (message instanceof Packet<?> packet) {
                packets.add(packet);
            }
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
        for (int i = 0; i < packets.size(); i++) {
            if (isOpenNotify(packets.get(i), subject, isOpen))
                return i;
        }
        return -1;
    }

    private static long countClosedNotifies(final List<Packet<?>> packets, final UUID subject) {
        return packets.stream().filter((packet) -> isOpenNotify(packet, subject, false)).count();
    }

    /**
     * @return Whether {@code packet} is a {@link NotifyInstrumentOpenPacket} saying
     * {@code subject}'s open state is {@code isOpen}
     */
    private static boolean isOpenNotify(final Packet<?> packet, final UUID subject, final boolean isOpen) {
        // GI's channel id scheme: <namespace>:<packet class simple name, lowercased>
        final Identifier id = Identifier.fromNamespaceAndPath("genshinstrument", "notifyinstrumentopenpacket");
        // Architectury sends payloads already encoded, in its own wrapper
        if (!(packet instanceof ClientboundCustomPayloadPacket(BufCustomPacketPayload payload)) || !payload.type().id().equals(id))
            return false;

        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(payload.payload()));
        return buf.readUUID().equals(subject) && (buf.readBoolean() == isOpen);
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


    @GameTest
    public void itemOpenSetsState(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.WINDSONG_LYRE.get(), InteractionHand.MAIN_HAND);

        check(helper, InstrumentEntityData.isOpen(player), "lyre not open after use");
        check(helper, InstrumentEntityData.isItem(player), "lyre not recorded as an item");
        check(helper, InstrumentEntityData.getHand(player) == InteractionHand.MAIN_HAND, "wrong hand");

        logout(player);
        helper.succeed();
    }

    @GameTest
    public void itemOpenSwingsOnTheClient(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        final InteractionResult result = openItem(player, GIItems.WINDSONG_LYRE.get(), InteractionHand.MAIN_HAND);

        check(helper, swingsFrom(result, InteractionResult.SwingSource.CLIENT),
            "opening the lyre does not leave the swing to the client: " + result);

        logout(player);
        helper.succeed();
    }

    @GameTest
    public void itemStaysOpenWhileHeld(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.FLORAL_ZITHER.get(), InteractionHand.MAIN_HAND);

        helper.runAfterDelay(20, () -> {
            check(helper, InstrumentEntityData.isOpen(player), "zither closed while still held");
            logout(player);
            helper.succeed();
        });
    }

    @GameTest
    public void itemClosesWhenRemovedFromHand(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.GLORIOUS_DRUM.get(), InteractionHand.MAIN_HAND);
        check(helper, InstrumentEntityData.isOpen(player), "drum not open after use");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        helper.succeedWhen(() -> {
            check(helper, !InstrumentEntityData.isOpen(player), "drum still open after leaving the hand");
            logout(player);
        });
    }

    @GameTest
    public void offhandItemTracksOffhand(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.UKULELE.get(), InteractionHand.OFF_HAND);
        check(helper, InstrumentEntityData.getHand(player) == InteractionHand.OFF_HAND, "wrong hand");

        // Emptying the other hand must not close it
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.runAfterDelay(5, () -> {
            check(helper, InstrumentEntityData.isOpen(player), "closed by emptying the main hand");

            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            helper.runAfterDelay(5, () -> {
                check(helper, !InstrumentEntityData.isOpen(player), "still open after the off hand was emptied");
                logout(player);
                helper.succeed();
            });
        });
    }

    @GameTest
    public void blockInstrumentClosesWhenTooFar(final GameTestHelper helper) {
        // GI has no block instruments of its own (EMI does), so open one at a bare position:
        // the distance check only reads the stored position.
        final BlockPos blockPos = helper.absolutePos(new BlockPos(1, 2, 1));
        final ServerPlayer player = player(helper, 1.5, 4.5); // ~3 blocks from the block's centre

        InstrumentPacketUtil.sendOpenPacket(player, (p) -> {}, blockPos);
        check(helper, InstrumentEntityData.isOpen(player) && !InstrumentEntityData.isItem(player),
            "block instrument not open");
        check(helper, blockPos.equals(InstrumentEntityData.getBlockPos(player)), "wrong block position stored");

        helper.runAfterDelay(5, () -> {
            check(helper, InstrumentEntityData.isOpen(player), "closed within 6 blocks");

            moveTo(helper, player, 1.5, 8.5); // 7 blocks away
            helper.runAfterDelay(5, () -> {
                check(helper, !InstrumentEntityData.isOpen(player), "still open 7 blocks away");
                logout(player);
                helper.succeed();
            });
        });
    }

    @GameTest
    public void closesOnLogout(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.NIGHTWIND_HORN.get(), InteractionHand.MAIN_HAND);
        check(helper, InstrumentEntityData.isOpen(player), "horn not open after use");

        logout(player);
        check(helper, !InstrumentEntityData.isOpen(player), "still open after logout");
        helper.succeed();
    }

    @GameTest
    public void logoutNotifiesOthersBeforeRemoval(final GameTestHelper helper) {
        final ServerPlayer a = player(helper, 1, 1);
        final ServerPlayer b = player(helper, 2, 2);
        openItem(a, GIItems.NIGHTWIND_HORN.get(), InteractionHand.MAIN_HAND);

        helper.succeedWhen(() -> {
            check(helper, TRACKING_PAIRS.contains(b.getUUID() + "->" + a.getUUID()), "B never started tracking A");
            drainSentPackets(b);
            logout(a);

            // Clients release A's held notes when told its instrument closed, which needs A's entity
            final List<Packet<?>> packets = drainSentPackets(b);
            final int closed = indexOfOpenNotify(packets, a.getUUID(), false);
            final int removed = indexOfRemoval(packets, a.getId());
            check(helper, closed != -1, "B was not told A's instrument closed");
            check(helper, removed != -1, "B was not told to remove A");
            check(helper, closed < removed, "B was told A's instrument closed only after removing A");
            logout(b);
        });
    }

    @GameTest
    public void startTrackingEventFires(final GameTestHelper helper) {
        final ServerPlayer a = player(helper, 1, 1);
        final ServerPlayer b = player(helper, 2, 2);

        helper.succeedWhen(() -> {
            check(helper, TRACKING_PAIRS.contains(b.getUUID() + "->" + a.getUUID()), "B never started tracking A");
            check(helper, TRACKING_PAIRS.contains(a.getUUID() + "->" + b.getUUID()), "A never started tracking B");
            logout(a);
            logout(b);
        });
    }

    @GameTest
    public void startTrackingPushesOpenState(final GameTestHelper helper) {
        final ServerPlayer a = player(helper, 1, 1);
        openItem(a, GIItems.VINTAGE_LYRE.get(), InteractionHand.MAIN_HAND);

        // B joins after A opened, so the open broadcast never reached it -
        // only the start-tracking push can tell it.
        final ServerPlayer b = player(helper, 2, 2);

        helper.succeedWhen(() -> {
            check(helper, TRACKING_PAIRS.contains(b.getUUID() + "->" + a.getUUID()), "B never started tracking A");
            check(helper, receivedOpenNotify(b, a.getUUID()), "B was not told A's instrument is open");
            logout(a);
            logout(b);
        });
    }

    @GameTest
    public void startTrackingSkipsClosedPlayers(final GameTestHelper helper) {
        final ServerPlayer a = player(helper, 1, 1);
        final ServerPlayer b = player(helper, 2, 2);

        helper.succeedWhen(() -> {
            check(helper, TRACKING_PAIRS.contains(b.getUUID() + "->" + a.getUUID()), "B never started tracking A");
            check(helper, !receivedOpenNotify(b, a.getUUID()), "B was told closed A is open");
            logout(a);
            logout(b);
        });
    }


    //#region Removing a block instrument

    @GameTest
    public void blockRemovalSkipsOfflinePastUsers(final GameTestHelper helper) {
        final BlockPos blockPos = placeBlockInstrument(helper, new BlockPos(1, 2, 1));
        final ServerPlayer past = player(helper, 2.5, 2.5);
        final ServerPlayer online = player(helper, 3.5, 3.5);

        openBlock(helper, past, blockPos);
        check(helper, InstrumentEntityData.isOpen(past), "block instrument not open after use");
        logout(past);

        // Used to throw: the block entity still lists the offline player
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);

        logout(online);
        helper.succeed();
    }

    @GameTest
    public void blockRemovalClosesCurrentUser(final GameTestHelper helper) {
        final BlockPos blockPos = placeBlockInstrument(helper, new BlockPos(1, 2, 1));
        final ServerPlayer user = player(helper, 2.5, 2.5);
        final ServerPlayer observer = player(helper, 3.5, 3.5);

        openBlock(helper, user, blockPos);
        check(helper, InstrumentEntityData.isOpen(user) && !InstrumentEntityData.isItem(user), "block instrument not open after use");
        drainSentPackets(observer);

        helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);

        check(helper, !InstrumentEntityData.isOpen(user), "still open after the block was removed");
        check(helper, blockClosesOf(user, blockPos) == 1, "close event not fired exactly once");
        check(helper, countClosedNotifies(drainSentPackets(observer), user.getUUID()) == 1,
            "observer not told exactly once that the instrument closed");

        logout(user);
        logout(observer);
        helper.succeed();
    }

    @GameTest
    public void blockRemovalKeepsPastUserOnAnotherInstrument(final GameTestHelper helper) {
        final BlockPos blockPos = placeBlockInstrument(helper, new BlockPos(1, 2, 1));
        final ServerPlayer player = player(helper, 2.5, 2.5);

        openBlock(helper, player, blockPos);
        openItem(player, GIItems.WINDSONG_LYRE.get(), InteractionHand.MAIN_HAND);

        helper.setBlock(new BlockPos(1, 2, 1), Blocks.AIR);

        check(helper, InstrumentEntityData.isOpen(player) && InstrumentEntityData.isItem(player),
            "item instrument closed by removing a block instrument opened before it");
        check(helper, blockClosesOf(player, blockPos) == 0, "close event fired for a block not in use");

        logout(player);
        helper.succeed();
    }

    @GameTest
    public void blockStateChangeKeepsUserOpen(final GameTestHelper helper) {
        final BlockPos blockPos = placeBlockInstrument(helper, new BlockPos(1, 2, 1));
        final ServerPlayer player = player(helper, 2.5, 2.5);

        openBlock(helper, player, blockPos);
        helper.setBlock(new BlockPos(1, 2, 1),
            GameTestContent.TEST_INSTRUMENT.defaultBlockState().setValue(TestInstrumentBlock.POWERED, true));

        check(helper, InstrumentEntityData.isOpen(player), "closed by a state change of the same block");

        logout(player);
        helper.succeed();
    }

    @GameTest
    public void blockOpenSwingsFromTheServer(final GameTestHelper helper) {
        final BlockPos blockPos = placeBlockInstrument(helper, new BlockPos(1, 2, 1));
        final ServerPlayer player = player(helper, 2.5, 2.5);

        final InteractionResult result = openBlock(helper, player, blockPos);
        check(helper, swingsFrom(result, InteractionResult.SwingSource.SERVER),
            "opening the block instrument does not swing from the server: " + result);

        logout(player);
        helper.succeed();
    }

    //#endregion


    //#region Saving

    @GameTest
    public void itemStateSavesAndLoads(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.WINDSONG_LYRE.get(), InteractionHand.OFF_HAND);

        final CompoundTag saved = save(player);
        check(helper, savedOpenState(saved).getStringOr("hand", "").equals("off_hand"),
            "hand not saved: " + savedOpenState(saved));

        InstrumentEntityData.setClosed(player);
        load(player, saved);
        check(helper, InstrumentEntityData.getOpenState(player).equals(InstrumentOpenState.item(InteractionHand.OFF_HAND)),
            "loaded " + InstrumentEntityData.getOpenState(player));

        logout(player);
        helper.succeed();
    }

    @GameTest
    public void blockStateSavesAndLoads(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        final BlockPos blockPos = helper.absolutePos(new BlockPos(1, 2, 1));
        InstrumentEntityData.setOpen(player, blockPos);

        final CompoundTag saved = save(player);

        InstrumentEntityData.setClosed(player);
        load(player, saved);
        //noinspection DataFlowIssue
        check(helper, blockPos.equals(InstrumentEntityData.getBlockPos(player)) && !InstrumentEntityData.isItem(player),
            "loaded " + InstrumentEntityData.getOpenState(player));

        logout(player);
        helper.succeed();
    }

    @GameTest
    public void closedStateSavesNothing(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);
        openItem(player, GIItems.WINDSONG_LYRE.get(), InteractionHand.MAIN_HAND);
        InstrumentPacketUtil.setInstrumentClosed(player);

        final CompoundTag saved = save(player);
        check(helper, !saved.getCompoundOrEmpty(AttachmentTarget.NBT_ATTACHMENT_KEY).contains(InstrumentEntityData.ATTACHMENT_ID.toString()),
            "closed state saved: " + savedOpenState(saved));

        logout(player);
        helper.succeed();
    }

    /**
     * Before 5.2, a Fabric mixin kept the state as an untyped tag under its own entity NBT key.
     * That data is dropped, not migrated: leaving closes the instrument, so it only ever held a closed state
     * unless the server crashed.
     */
    @GameTest
    public void prePlayerAttachmentDataIsDropped(final GameTestHelper helper) {
        final ServerPlayer player = player(helper, 1, 1);

        final CompoundTag oldData = new CompoundTag();
        oldData.putBoolean("InstrumentOpen", true);
        oldData.putBoolean("IsItem", true);
        final CompoundTag saved = save(player);
        saved.put(OLD_FABRIC_DATA_KEY, oldData);

        load(player, saved);
        check(helper, !InstrumentEntityData.isOpen(player), "old data was read");
        check(helper, !save(player).contains(OLD_FABRIC_DATA_KEY), "old data saved back");

        logout(player);
        helper.succeed();
    }

    //#endregion

}
