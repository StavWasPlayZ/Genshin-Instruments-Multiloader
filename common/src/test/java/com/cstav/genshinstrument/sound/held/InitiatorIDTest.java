package com.cstav.genshinstrument.sound.held;

import com.cstav.genshinstrument.sound.held.InitiatorID.Type;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class InitiatorIDTest {

    @Test
    void entityIdRoundTripsThroughString() {
        final InitiatorID id = InitiatorID.fromEntityId(42);

        assertEquals("entity:42", id.toString());
        assertEquals(id, new InitiatorID(id.toString()));
    }

    @Test
    void identifierMayContainColons() {
        final InitiatorID id = new InitiatorID(Type.OTHER, "minecraft:zombie");
        final InitiatorID parsed = new InitiatorID(id.toString());

        assertEquals(id, parsed);
        assertEquals("minecraft:zombie", parsed.identifier());
    }

    @Test
    void typesKeepTheirWireIds() {
        assertEquals(Type.ENTITY, Type.byId("entity"));
        assertEquals(Type.BLOCK, Type.byId("block"));
        assertEquals(Type.OTHER, Type.byId("other"));
    }

    @Test
    void rejectsMalformedIds() {
        assertThrows(IllegalArgumentException.class, () -> new InitiatorID("entity"));
        assertThrows(IllegalArgumentException.class, () -> new InitiatorID("bogus:1"));
    }

    @Test
    void enforcesMaxLength() {
        final int maxIdentifier = InitiatorID.MAX_UTF_LEN - 1 - Type.OTHER.id.length();

        assertDoesNotThrow(() -> new InitiatorID(Type.OTHER, "a".repeat(maxIdentifier)));
        assertThrows(IllegalArgumentException.class, () -> new InitiatorID(Type.OTHER, "a".repeat(maxIdentifier + 1)));
    }

    @Test
    void roundTripsThroughNetwork() {
        for (final InitiatorID id : new InitiatorID[] {
            InitiatorID.fromEntityId(7), new InitiatorID(Type.OTHER, "minecraft:zombie"),
            new InitiatorID(Type.BLOCK, "x1y-2z3")
        }) {
            final FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            id.writeToNetwork(buf);

            assertEquals(id, InitiatorID.readFromNetwork(buf));
            assertEquals(0, buf.readableBytes());
        }
    }

    @Test
    void getEitherPrefersCustomId() {
        final InitiatorID custom = new InitiatorID(Type.OTHER, "custom");

        assertEquals(custom, InitiatorID.getEither(Optional.of(3), Optional.of(custom)));
        assertEquals(InitiatorID.fromEntityId(3), InitiatorID.getEither(Optional.of(3), Optional.empty()));
    }
}
