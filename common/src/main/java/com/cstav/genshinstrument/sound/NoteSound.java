package com.cstav.genshinstrument.sound;

import java.util.Optional;

import com.cstav.genshinstrument.networking.IgnoredPacketException;
import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.sound.registrar.NoteSoundRegistrar;
import com.cstav.genshinstrument.util.ClientBridge;
import com.cstav.genshinstrument.util.LabelUtil;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.ApiStatus.Internal;

/**
 * A class holding sound information for an instrument's note
 */
public class NoteSound {
    public static final SoundSource INSTRUMENT_SOUND_SOURCE = SoundSource.RECORDS;

    /**
     * The range at which players with Mixed instrument sound type will start to hear Mono.
    */
    public static final double STEREO_RANGE = 5.5;
    /**
     * The range from which players will hear instruments from their local sound output rather than the level's
     */
    public static final double LOCAL_RANGE = STEREO_RANGE;

    public static final int
        MIN_PITCH = -LabelUtil.NOTES_PER_SCALE,
        MAX_PITCH = LabelUtil.NOTES_PER_SCALE
    ;



    public final int index;
    public final Identifier baseSoundLocation;

    public SoundEvent mono;
    public SoundEvent stereo;

    /**
     * Constructor for assigning mono & stereo lazily
     * @apiNote Please use {@link NoteSoundRegistrar}!
     */
    @Internal
    public NoteSound(int index, Identifier baseSoundLocation) {
        this.index = index;
        this.baseSoundLocation = baseSoundLocation;
    }
    

    public SoundEvent getMono() {
        return mono;
    }

    public boolean hasStereo() {
        return stereo != null;
    }
    public SoundEvent getStereo() {
        return stereo;
    }

    public NoteSound[] getSoundsArr() {
        return NoteSoundRegistrar.getSounds(baseSoundLocation);
    }

    /**
     * Transposes this note by getting the note that is {@code amount} units
     * away from this note. Utilizes this note's {@link NoteSound#getSoundsArr() sound array}.
     * @param amount The unit amount of transposition. Can be positive or negative.
     * @return The note corresponding to the transposition
     */
    public NoteSoundReuslt transpose(final int amount) {
        final NoteSound[] sounds = getSoundsArr();
        int newIndex = amount + index;

        // Floored, so that stepping below the first sound counts as an octave down
        final int delta = Math.floorDiv(newIndex, sounds.length);

        if (delta != 0) {
            // We can only go up/down 1 octave
            if ((delta < -1) || (delta > 1))
                return new NoteSoundReuslt(null, delta);

            newIndex -= sounds.length * delta;
        }

        return new NoteSoundReuslt(sounds[newIndex], delta);
    }


    /**
     * Determines which sound type should play based on this player's distance from the instrument player.
     * <p>This method is fired from the server.</p>
     * @param playDistSqr The distance between this player and the position of the note's sound sqared
     * @return Either the Mono or Stereo sound, based on the client's preference.
     */
    @Environment(EnvType.CLIENT)
    public SoundEvent getByPreference(final double playDistSqr) {
        return ClientBridge.get().getByPreference(this, playDistSqr);
    }
    /**
     * Returns the literal preference of the client. Defaults to Stereo.
     * <p>This method is usually fired from the client.</p>
     * <p>Shorthand for {@code getByPreference(0)}</p>
     * @return Either the Mono or Stereo sound, based on the client's preference
     */
    @Environment(EnvType.CLIENT)
    public SoundEvent getByPreference() {
        return getByPreference(0);
    }


    /**
     * A method for packets to use for playing this note on the client's end.
     * Will also stop the client's background music per preference.
     * @param initiatorID The ID of the player who initiated the sound. Empty for when it wasn't a player.
     * @param meta Additional metadata of the Note Sound being played
     */
    @Environment(EnvType.CLIENT)
    public void playFromServer(Optional<Integer> initiatorID, NoteSoundMetadata meta) {
        ClientBridge.get().playFromServer(this, initiatorID, meta);
    }


    /**
     * Plays this sound locally. Treats the given {@code pitch} as a Minecraft pitch.
     */
    @Environment(EnvType.CLIENT)
    public void playLocally(float pitch, float volume, BlockPos pos, double playDistSqr) {
        ClientBridge.get().playLocally(this, pitch, volume, pos, playDistSqr);
    }

    /**
     * Plays this sound locally. Treats the given {@code pitch} as a Minecraft pitch.
     */
    @Environment(EnvType.CLIENT)
    public void playLocally(float pitch, float volume, BlockPos pos) {
        playLocally(
            pitch, volume,
            pos,
            ClientBridge.get().player().position().distanceToSqr(Vec3.atCenterOf(pos))
        );
    }

    /**
     * <p>Plays this note locally.</p>
     * Treats the given {@code pitch} as a note offset pitch,
     * thus performs a conversion from note offset pitch to Minecraft pitch.
     * @see NoteSound#getPitchByNoteOffset
     */
    @Environment(EnvType.CLIENT)
    public void playLocally(int pitch, float volume, BlockPos pos, double playDistSqr) {
        playLocally(getPitchByNoteOffset(clampPitch(pitch)), volume, pos, playDistSqr);
    }
    /**
     * <p>Plays this note locally.</p>
     * Treats the given {@code pitch} as a note offset pitch,
     * thus performs a conversion from note offset pitch to Minecraft pitch.
     * @see NoteSound#getPitchByNoteOffset
     */
    @Environment(EnvType.CLIENT)
    public void playLocally(int pitch, float volume, BlockPos pos) {
        playLocally(
            getPitchByNoteOffset(clampPitch(pitch)),
            volume,
            pos,
            ClientBridge.get().player().position().distanceToSqr(Vec3.atCenterOf(pos))
        );
    }


    /**
     * Clams the given {@code pitch} between the set range
     */
    /**
     * @return Whether the provided pitch is within {@link #MIN_PITCH} and {@link #MAX_PITCH}
     */
    public static boolean isPitchInRange(final int pitch) {
        return (pitch >= MIN_PITCH) && (pitch <= MAX_PITCH);
    }

    public static int clampPitch(final int pitch) {
        return (int)Mth.clamp(pitch, MIN_PITCH, MAX_PITCH);
    }
    /**
     * Converts the given note offset to Minecraft pitch.
     * @apiNote Formula taken from
     * <a href="https://github.com/Specy/genshin-music/blob/bb8229a279c7e5885ad3ab270b7afbe41f00d1c2/src/lib/Utilities.ts#L207C4-L207C4">
     * Specy's Genshin music app
     * </a>
     */
    public static float getPitchByNoteOffset(final int pitch) {
        return (float)Math.pow(2, (double)pitch / LabelUtil.NOTES_PER_SCALE);
    }



    public void writeToNetwork(final FriendlyByteBuf buf) {
        buf.writeIdentifier(baseSoundLocation);
        buf.writeInt(index);
    }
    /**
     * @throws IgnoredPacketException If no such sound is registered
     */
    public static NoteSound readFromNetwork(final FriendlyByteBuf buf) {
        final Identifier location = buf.readIdentifier();
        final int index = buf.readInt();

        final NoteSound[] sounds = NoteSoundRegistrar.getSounds(location);
        if ((sounds == null) || (index < 0) || (index >= sounds.length))
            throw new IgnoredPacketException("Unknown note sound " + location + " #" + index);

        return sounds[index];
    }


    @Override
    public boolean equals(Object obj) {
        if (this == obj)
            return true;

        if (!(obj instanceof NoteSound other))
            return false;

        return baseSoundLocation.equals(other.baseSoundLocation) && (index == other.index);
    }
}
