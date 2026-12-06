package com.cstav.genshinstrument.networking.packet.instrument;

import com.cstav.genshinstrument.networking.IModPacket;
import com.cstav.genshinstrument.networking.IgnoredPacketException;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteButtonIdentifier;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteButtonIdentifiers;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteGridButtonIdentifier;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SHeldNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.CloseInstrumentPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.NotifyInstrumentOpenPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.OpenInstrumentPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.S2CHeldNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.S2CNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.util.HeldSoundPhase;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.cstav.genshinstrument.sound.held.InitiatorID;
import com.cstav.genshinstrument.sound.held.InitiatorID.Type;
import com.cstav.genshinstrument.sound.registrar.HeldNoteSoundRegistrar;
import com.cstav.genshinstrument.sound.registrar.NoteSoundRegistrar;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Writes each packet to a buffer and reads it back through {@link IModPacket#decode}, like the network does
 */
class InstrumentPacketsTest {
    private static final ResourceLocation
        NOTES = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "packet_notes"),
        HELD = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "packet_held"),
        INSTRUMENT = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "packet_instrument");

    private static NoteSound[] notes;
    private static HeldNoteSound[] held;

    private static final NoteSoundMetadata META = new NoteSoundMetadata(
        new BlockPos(5, 70, -9), 3, 80, INSTRUMENT, Optional.of(new NoteGridButtonIdentifier(2, 1))
    );

    @BeforeAll
    static void register() {
        NoteButtonIdentifiers.register(NoteGridButtonIdentifier.class);

        notes = new NoteSoundRegistrar(NOTES).register(sounds(NOTES));
        held = new HeldNoteSoundRegistrar(HELD)
            .attackBuilder((nsr) -> sounds(HELD))
            .holdBuilder((nsr) -> sounds(HELD))
            .register(2);
    }

    private static NoteSound[] sounds(final ResourceLocation location) {
        final NoteSound[] sounds = new NoteSound[4];

        for (int i = 0; i < sounds.length; i++) {
            sounds[i] = new NoteSound(i, location);
        }

        return sounds;
    }


    /**
     * Writes the packet, decodes it, and checks that the decoded packet consumed everything
     * and writes the very same bytes.
     */
    private static <T extends IModPacket> T roundTrip(final T packet) {
        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        packet.write(buf);
        final byte[] written = ByteBufUtil.getBytes(buf);

        @SuppressWarnings("unchecked")
        final T read = IModPacket.decode((Class<T>) packet.getClass(), buf);

        assertNotNull(read);
        assertEquals(0, buf.readableBytes(), "Decoding left bytes unread");

        final FriendlyByteBuf rewritten = new FriendlyByteBuf(Unpooled.buffer());
        read.write(rewritten);
        assertArrayEquals(written, ByteBufUtil.getBytes(rewritten));

        return read;
    }


    @Test
    void soundsAreSentByLocationAndIndex() {
        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        notes[2].writeToNetwork(buf);
        held[3].writeToNetwork(buf);

        assertSame(notes[2], NoteSound.readFromNetwork(buf));
        assertSame(held[3], HeldNoteSound.readFromNetwork(buf));
        assertEquals(0, buf.readableBytes());
    }


    @Test
    void unknownSoundsAreIgnored() {
        final ResourceLocation unknown = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "packet_unknown");

        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        new NoteSound(0, unknown).writeToNetwork(buf);
        notes[0].writeToNetwork(buf);
        buf.writeResourceLocation(NOTES);
        buf.writeInt(notes.length);

        assertThrows(IgnoredPacketException.class, () -> NoteSound.readFromNetwork(buf));
        assertThrows(IgnoredPacketException.class, () -> HeldNoteSound.readFromNetwork(buf));
        assertThrows(IgnoredPacketException.class, () -> NoteSound.readFromNetwork(buf));
    }

    @Test
    void packetsWithUnknownSoundsAreDropped() {
        final ResourceLocation unknown = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "packet_unknown");

        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        new C2SNoteSoundPacket(new NoteSound(0, unknown), META).write(buf);

        assertNull(IModPacket.decode(C2SNoteSoundPacket.class, buf));
    }

    @Test
    void packetsWithUnknownIdentifiersAreDropped() {
        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        new C2SNoteSoundPacket(notes[0], META).write(buf);

        // Swap the identifier's class name for an unregistered one
        final FriendlyByteBuf tampered = new FriendlyByteBuf(Unpooled.buffer());
        notes[0].writeToNetwork(tampered);
        new NoteSoundMetadata(META.pos(), META.pitch(), META.volume(), META.instrumentId(), Optional.empty())
            .write(tampered);
        tampered.writerIndex(tampered.writerIndex() - 1);
        tampered.writeBoolean(true);
        tampered.writeUtf(NoteButtonIdentifier.class.getName());

        assertNotNull(IModPacket.decode(C2SNoteSoundPacket.class, buf));
        assertNull(IModPacket.decode(C2SNoteSoundPacket.class, tampered));
    }


    @Test
    void s2cNoteSoundPacket() {
        for (final Optional<Integer> initiator : List.of(Optional.of(17), Optional.<Integer>empty())) {
            final S2CNoteSoundPacket read = roundTrip(new S2CNoteSoundPacket(initiator, notes[1], META));

            assertEquals(initiator, read.initiatorID);
            assertSame(notes[1], read.sound);
            assertEquals(META, read.meta);
        }
    }

    @Test
    void c2sNoteSoundPacket() {
        final C2SNoteSoundPacket read = roundTrip(new C2SNoteSoundPacket(notes[3], META));

        assertSame(notes[3], read.sound);
        assertEquals(META, read.meta);
    }

    @Test
    void s2cHeldNoteSoundPacket() {
        final InitiatorID custom = new InitiatorID(Type.BLOCK, "x1y2z3");

        final S2CHeldNoteSoundPacket entityRead = roundTrip(new S2CHeldNoteSoundPacket(
            Optional.of(9), Optional.empty(), held[0], META, HeldSoundPhase.ATTACK
        ));
        assertEquals(Optional.of(9), entityRead.initiatorID);
        assertEquals(Optional.empty(), entityRead.oInitiatorID);
        assertSame(held[0], entityRead.sound);
        assertEquals(META, entityRead.meta);
        assertEquals(HeldSoundPhase.ATTACK, entityRead.phase);

        final S2CHeldNoteSoundPacket customRead = roundTrip(new S2CHeldNoteSoundPacket(
            Optional.empty(), Optional.of(custom), held[2], META, HeldSoundPhase.RELEASE
        ));
        assertEquals(Optional.empty(), customRead.initiatorID);
        assertEquals(Optional.of(custom), customRead.oInitiatorID);
        assertSame(held[2], customRead.sound);
        assertEquals(HeldSoundPhase.RELEASE, customRead.phase);
    }

    @Test
    void c2sHeldNoteSoundPacket() {
        for (final HeldSoundPhase phase : HeldSoundPhase.values()) {
            final C2SHeldNoteSoundPacket read = roundTrip(new C2SHeldNoteSoundPacket(held[1], META, phase));

            assertSame(held[1], read.sound);
            assertEquals(META, read.meta);
            assertEquals(phase, read.phase);
        }
    }


    @Test
    void notifyInstrumentOpenPacket() {
        final UUID player = UUID.randomUUID();

        for (final NotifyInstrumentOpenPacket packet : new NotifyInstrumentOpenPacket[] {
            new NotifyInstrumentOpenPacket(player),
            new NotifyInstrumentOpenPacket(player, new BlockPos(-4, 100, 8)),
            new NotifyInstrumentOpenPacket(player, InteractionHand.MAIN_HAND),
            new NotifyInstrumentOpenPacket(player, InteractionHand.OFF_HAND)
        }) {
            roundTrip(packet);
        }
    }

    @Test
    void notifyInstrumentOpenConstructorsSetTheirState() {
        final UUID player = UUID.randomUUID();
        final BlockPos pos = new BlockPos(1, 2, 3);

        assertEquals(expectedOpenPacket(player, false, Optional.empty(), Optional.empty()),
            written(new NotifyInstrumentOpenPacket(player)));
        assertEquals(expectedOpenPacket(player, true, Optional.of(pos), Optional.empty()),
            written(new NotifyInstrumentOpenPacket(player, pos)));
        assertEquals(expectedOpenPacket(player, true, Optional.empty(), Optional.of(InteractionHand.OFF_HAND)),
            written(new NotifyInstrumentOpenPacket(player, InteractionHand.OFF_HAND)));
    }

    // The packet's state is private, so compare it by its wire format
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType")
    private static String expectedOpenPacket(UUID player, boolean isOpen,
                                             Optional<BlockPos> pos, Optional<InteractionHand> hand) {
        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUUID(player);
        buf.writeBoolean(isOpen);
        buf.writeOptional(pos, (b, p) -> b.writeBlockPos(p));
        buf.writeOptional(hand, FriendlyByteBuf::writeEnum);
        return ByteBufUtil.hexDump(buf);
    }
    private static String written(final IModPacket packet) {
        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        packet.write(buf);
        return ByteBufUtil.hexDump(buf);
    }


    @Test
    void openInstrumentPacket() {
        final OpenInstrumentPacket packet = new OpenInstrumentPacket(INSTRUMENT);
        roundTrip(packet);

        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        packet.write(buf);
        assertEquals(INSTRUMENT, buf.readResourceLocation());
    }

    @Test
    void closeInstrumentPacketIsEmpty() {
        assertEquals("", written(roundTrip(new CloseInstrumentPacket())));
    }
}
