package com.cstav.genshinstrument.sound;

import com.cstav.genshinstrument.networking.packet.instrument.util.InstrumentPacketUtil;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A positional note sound that stays audible up to {@link InstrumentPacketUtil#PLAY_DISTANCE},
 * the distance notes are sent to other players from.
 */
@Environment(EnvType.CLIENT)
public class NoteSoundInstance extends SimpleSoundInstance {

    public NoteSoundInstance(SoundEvent sound, SoundSource source, float volume, float pitch, BlockPos pos) {
        super(sound, source, volume, pitch, SoundInstance.createUnseededRandom(), pos);
    }

    @SuppressWarnings("NullableProblems")
    @Override
    public @Nullable WeighedSoundEvents resolve(final @NotNull SoundManager manager) {
        final WeighedSoundEvents soundEvents = super.resolve(manager);
        sound = withPlayRange(sound);
        return soundEvents;
    }


    /**
     * The client attenuates a positional sound to silence at its {@code attenuation_distance}
     * from {@code sounds.json} (16 blocks by default). A {@link SoundEvent}'s range only matters
     * to the server when it broadcasts the sound.
     *
     * @return The provided sound, audible up to at least {@link InstrumentPacketUtil#PLAY_DISTANCE}
     */
    public static Sound withPlayRange(final Sound sound) {
        if (sound.getAttenuationDistance() >= InstrumentPacketUtil.PLAY_DISTANCE)
            return sound;

        // A missing sounds.json entry (e.g. a broken addon) or a resource pack muting the sound.
        // Vanilla recognizes these by identity, so a copy would be played as a missing file.
        if (sound == SoundManager.EMPTY_SOUND || sound == SoundManager.INTENTIONALLY_EMPTY_SOUND)
            return sound;

        return new Sound(
            sound.getLocation().toString(),
            sound.getVolume(), sound.getPitch(), sound.getWeight(),
            sound.getType(), sound.shouldStream(), sound.shouldPreload(),
            InstrumentPacketUtil.PLAY_DISTANCE
        );
    }

}
