package com.cstav.genshinstrument.sound.held;

import com.cstav.genshinstrument.networking.IgnoredPacketException;
import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.networking.packet.instrument.util.HeldSoundPhase;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.registrar.HeldNoteSoundRegistrar;
import com.cstav.genshinstrument.util.ClientBridge;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Optional;

/**
 * A container for {@link NoteSound}s that act together
 * as a holdable note sound.
 * <p>The attack sound plays once at the beginning, and the hold
 * sound is held and repeated until released.</p>
 */
public record HeldNoteSound(
    ResourceLocation baseSoundLocation, int index,
    NoteSound attack,
    NoteSound hold,
    @Nullable NoteSound release,

    float holdDuration,
    float holdDelay,
    float chainedHoldDelay,
    float decay,
    float releaseFadeOut,
    float fullHoldFadeoutTime
) {

    public NoteSound getSound(final Phase phase) {
        return switch (phase) {
            case HOLD -> hold;
            case ATTACK -> attack;
            case RELEASE -> release;
        };
    }

    public static NoteSound[] getSounds(final HeldNoteSound[] sounds, final Phase phase) {
        return Arrays.stream(sounds)
            .map((sound) -> sound.getSound(phase))
            .toArray(NoteSound[]::new);
    }


    /**
     * A held note sound instance for 3rd party trigger
     */
    @Environment(EnvType.CLIENT)
    public void startPlaying(int notePitch, float volume, Entity initiator, BlockPos pos,
                             InitiatorID initiatorId, ResourceLocation instrumentId) {
        ClientBridge.get().startPlaying(this, notePitch, volume, initiator, pos, initiatorId, instrumentId);
    }
    /**
     * A held note sound instance for 3rd party trigger
     */
    @Environment(EnvType.CLIENT)
    public void startPlaying(int notePitch, float volume, Entity initiator,
                             InitiatorID initiatorId, ResourceLocation instrumentId) {
        startPlaying(notePitch, volume, initiator, null, initiatorId, instrumentId);
    }
    /**
     * A held note sound instance for 3rd party trigger
     */
    @Environment(EnvType.CLIENT)
    public void startPlaying(int notePitch, float volume, Entity initiator, ResourceLocation instrumentId) {
        startPlaying(notePitch, volume, initiator, InitiatorID.fromEntity(initiator), instrumentId);
    }
    /**
     * A held note sound instance for 3rd party trigger
     */
    @Environment(EnvType.CLIENT)
    public void startPlaying(int notePitch, float volume, BlockPos pos,
                             InitiatorID initiatorId, ResourceLocation instrumentId) {
        startPlaying(notePitch, volume, null, pos, initiatorId, instrumentId);
    }
    /**
     * A held note sound instance for local playing
     */
    @Environment(EnvType.CLIENT)
    public void startPlaying(int notePitch, float volume, ResourceLocation instrumentId) {
        startPlaying(notePitch, volume, ClientBridge.get().player(), instrumentId);
    }


    //#region Play From Server

    /**
     * A method for packets to use for playing this note on the client's end.
     * Will also stop the client's background music per preference.
     * @param initiatorId The ID of the entity who initiated the sound. Empty for when it wasn't an entity.
     * @param oInitiatorId The initiator ID of the non-player initiator.
     * @param meta Additional metadata of the Note Sound being played
     */
    @Environment(EnvType.CLIENT)
    public void playFromServer(Optional<Integer> initiatorId, Optional<InitiatorID> oInitiatorId,
                               NoteSoundMetadata meta, HeldSoundPhase phase) {
        ClientBridge.get().playFromServer(this, initiatorId, oInitiatorId, meta, phase);
    }

    //#endregion

    public void writeToNetwork(final FriendlyByteBuf buf) {
        buf.writeResourceLocation(baseSoundLocation);
        buf.writeInt(index);
    }
    /**
     * @throws IgnoredPacketException If no such sound is registered
     */
    public static HeldNoteSound readFromNetwork(final FriendlyByteBuf buf) {
        final ResourceLocation location = buf.readResourceLocation();
        final int index = buf.readInt();

        final HeldNoteSound[] sounds = HeldNoteSoundRegistrar.getSounds(location);
        if ((sounds == null) || (index < 0) || (index >= sounds.length))
            throw new IgnoredPacketException("Unknown held note sound " + location + " #" + index);

        return sounds[index];
    }


    public enum Phase {
        ATTACK, HOLD, RELEASE
    }

}