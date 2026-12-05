package com.cstav.genshinstrument.networking.packet.instrument;

import com.cstav.genshinstrument.networking.IgnoredPacketException;
import com.cstav.genshinstrument.networking.buttonidentifier.DjemDjemDrumNoteIdentifier;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteButtonIdentifier;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteButtonIdentifiers;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteGridButtonIdentifier;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class NoteSoundMetadataTest {
    private static final ResourceLocation INSTRUMENT = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "metadata_lyre");

    // GInstrumentMod.init registers these in game; the Glorious Drum's needs GISounds, which needs Architectury
    @BeforeAll
    static void registerIdentifiers() {
        NoteButtonIdentifiers.register(NoteGridButtonIdentifier.class, DjemDjemDrumNoteIdentifier.class);
    }

    private static NoteSoundMetadata roundTrip(final NoteSoundMetadata meta) {
        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        meta.write(buf);

        final NoteSoundMetadata read = NoteSoundMetadata.read(buf);
        assertEquals(0, buf.readableBytes());
        return read;
    }


    @Test
    void roundTripsWithoutIdentifier() {
        final NoteSoundMetadata meta = new NoteSoundMetadata(
            new BlockPos(-30_000, -64, 12_345), -12, 100, INSTRUMENT, Optional.empty()
        );

        assertEquals(meta, roundTrip(meta));
    }

    @Test
    void roundTripsGridIdentifier() {
        final NoteSoundMetadata meta = new NoteSoundMetadata(
            BlockPos.ZERO, 12, 0, INSTRUMENT, Optional.of(new NoteGridButtonIdentifier(6, 2))
        );
        final NoteSoundMetadata read = roundTrip(meta);

        assertEquals(meta, read);
        final NoteGridButtonIdentifier identifier = assertInstanceOf(NoteGridButtonIdentifier.class,
            read.noteIdentifier().orElseThrow());
        assertEquals(6, identifier.row);
        assertEquals(2, identifier.column);
    }

    @Test
    void roundTripsDrumIdentifier() {
        final NoteSoundMetadata meta = new NoteSoundMetadata(
            new BlockPos(1, 2, 3), 0, 75, INSTRUMENT, Optional.of(new DjemDjemDrumNoteIdentifier(4))
        );
        final NoteSoundMetadata read = roundTrip(meta);

        assertEquals(meta, read);
        assertEquals(4, assertInstanceOf(DjemDjemDrumNoteIdentifier.class, read.noteIdentifier().orElseThrow()).index);
    }


    // The order is deliberate: each assertion calls equals on its first argument
    @SuppressWarnings("MisorderedAssertEqualsArguments")
    @Test
    void identifiersOnlyMatchTheirOwnKind() {
        final NoteButtonIdentifier grid = new NoteGridButtonIdentifier(1, 0);

        assertEquals(grid, new NoteGridButtonIdentifier(1, 0));
        assertNotEquals(grid, new NoteGridButtonIdentifier(0, 1));
        assertNotEquals(grid, new DjemDjemDrumNoteIdentifier(1));
        assertNotEquals(new DjemDjemDrumNoteIdentifier(1), grid);
    }

    @Test
    void unregisteredIdentifiersAreIgnored() {
        final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf(NoteButtonIdentifier.class.getName());

        assertThrows(IgnoredPacketException.class, () -> NoteButtonIdentifier.readFromNetwork(buf));
    }
}
