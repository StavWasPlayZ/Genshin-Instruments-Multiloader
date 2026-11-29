package com.cstav.genshinstrument.sound.held;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * A tuple holding an initiator type and identifier.
 */
public record InitiatorID(Type type, String identifier) {
    public static final int MAX_UTF_LEN = 65; // account for ":"

    /**
     * What kind of initiator an {@link InitiatorID} identifies.
     * Sent over the network as its {@link #id}.
     */
    public enum Type {
        /**
         * An entity; the identifier is its {@link Entity#getId() entity ID}
         */
        ENTITY("entity"),
        /**
         * A block, played at its position; the identifier is up to the initiator,
         * as long as it is unique to that block
         */
        BLOCK("block"),
        /**
         * Anything else; the identifier is up to the initiator
         */
        OTHER("other");

        public final String id;

        Type(final String id) {
            this.id = id;
        }

        public static Type byId(final String id) {
            for (final Type type : values()) {
                if (type.id.equals(id))
                    return type;
            }

            throw new IllegalArgumentException("Unknown initiator type: " + id);
        }
    }

    public InitiatorID {
        if ((type.id.length() + identifier.length()) > MAX_UTF_LEN - 1) {
            throw new IllegalArgumentException("Initiator type and ID must not exceed length " + MAX_UTF_LEN);
        }
    }

    /**
     * @param id In the format of {@code type}:{@code identifier}
     */
    public InitiatorID(String id) {
        this(decompose(id));
    }
    private InitiatorID(String[] decomposed) {
        this(Type.byId(decomposed[0]), decomposed[1]);
    }

    private static String[] decompose(final String id) {
        // The identifier may contain colons of its own (e.g. a resource location)
        final String[] result = id.split(":", 2);

        if (result.length != 2)
            throw new IllegalArgumentException("ID must be in the format of type:identifier - received " + id);

        return result;
    }


    /**
     * @param initiatorId The entity initiator's ID
     * @param oInitiatorId The custom initiator ID
     * @return The custom initiator ID if possible, otherwise
     * the entity's.
     */
    public static InitiatorID getEither(final Optional<Integer> initiatorId, final Optional<InitiatorID> oInitiatorId) {
        return oInitiatorId.orElseGet(() -> assertIIDPresent(
            initiatorId.map(InitiatorID::fromEntityId)
        ));
    }

    /**
     * Asserts that the initiator ID provided is present, and returns it.
     * Throws an {@link AssertionError} otherwise.
     */
    private static InitiatorID assertIIDPresent(Optional<InitiatorID> initiatorID) {
        assert initiatorID.isPresent() : "Must either have an entity initiator or an initiator ID!";
        return initiatorID.get();
    }


    /**
     * @return The initiator ID for the provided object.
     */
    public static InitiatorID fromObj(@NotNull Object initiator) {
        return (initiator instanceof Entity entity)
            ? fromEntity(entity)
            : new InitiatorID(Type.OTHER, initiator.toString());
    }
    public static InitiatorID fromEntity(@NotNull Entity entity) {
        return fromEntityId(entity.getId());
    }
    public static InitiatorID fromEntityId(final int entityId) {
        return new InitiatorID(Type.ENTITY, String.valueOf(entityId));
    }


    public static InitiatorID readFromNetwork(final FriendlyByteBuf buf) {
        return new InitiatorID(
            Type.byId(buf.readUtf()),
            buf.readUtf()
        );
    }

    public void writeToNetwork(final FriendlyByteBuf buf) {
        buf.writeUtf(type.id);
        buf.writeUtf(identifier);
    }


    public @NotNull String toString() {
        return String.format("%s:%s", type.id, identifier);
    }

}
