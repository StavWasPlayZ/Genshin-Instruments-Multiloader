package com.cstav.genshinstrument.client;

import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.config.enumType.InstrumentChannelType;
import com.cstav.genshinstrument.client.gui.screen.instrument.InstrumentScreenRegistry;
import com.cstav.genshinstrument.client.util.ClientUtil;
import com.cstav.genshinstrument.event.HeldNoteSoundPlayedEvent;
import com.cstav.genshinstrument.event.HeldNoteSoundPlayedEvent.HeldNoteSoundPlayedEventArgs;
import com.cstav.genshinstrument.event.NoteSoundPlayedEvent;
import com.cstav.genshinstrument.event.NoteSoundPlayedEvent.NoteSoundPlayedEventArgs;
import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.networking.packet.instrument.util.HeldSoundPhase;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.NoteSoundInstance;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound.Phase;
import com.cstav.genshinstrument.sound.held.HeldNoteSoundInstance;
import com.cstav.genshinstrument.sound.held.HeldNoteSounds;
import com.cstav.genshinstrument.sound.held.InitiatorID;
import com.cstav.genshinstrument.util.ClientBridge;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Optional;

import static com.cstav.genshinstrument.sound.NoteSound.INSTRUMENT_SOUND_SOURCE;

@Environment(EnvType.CLIENT)
public class ClientBridgeImpl extends ClientBridge {

    @Override
    public Level level() {
        return Minecraft.getInstance().level;
    }
    @Override
    public Player player() {
        return Minecraft.getInstance().player;
    }

    @Override
    public boolean accurateNotes() {
        return ModClientConfigs.ACCURATE_NOTES.get();
    }

    @Override
    public void openInstrumentScreen(final ResourceLocation instrumentId) {
        InstrumentScreenRegistry.setScreenByID(instrumentId);
    }


    //#region NoteSound

    @Override
    public SoundEvent getByPreference(final NoteSound sound, final double playDistSqr) {
        if (!sound.hasStereo())
            return sound.mono;

        final InstrumentChannelType preference = ModClientConfigs.CHANNEL_TYPE.get();

        return switch(preference) {
            case MIXED -> (metInstrumentVolume() && (playDistSqr <= Mth.square(NoteSound.STEREO_RANGE)))
                ? sound.stereo : sound.mono;

            case STEREO -> sound.stereo;
            case MONO -> sound.mono;
        };
    }

    /**
     * @return True if the instrument volume is set to 100%
     */
    private static boolean metInstrumentVolume() {
        return Minecraft.getInstance().options.getSoundSourceVolume(INSTRUMENT_SOUND_SOURCE) == 1;
    }

    @Override
    public void playFromServer(final NoteSound sound, final Optional<Integer> initiatorID, final NoteSoundMetadata meta) {
        final Player player = Minecraft.getInstance().player;
        if (player == null)
            return;

        final Level level = player.level();
        final Entity initiator = initiatorID.map(level::getEntity).orElse(null);

        final double playDistSqr = meta.pos().getCenter().distanceToSqr(player.position());
        ClientUtil.stopMusicIfClose(playDistSqr);

        NoteSoundPlayedEvent.fire(
            (initiator == null)
                ? new NoteSoundPlayedEventArgs(level, sound, meta)
                : new NoteSoundPlayedEventArgs(initiator, sound, meta)
        );


        // Do not play for oneself.
        if (player.equals(initiator))
            return;

        final float mcPitch = NoteSound.getPitchByNoteOffset(NoteSound.clampPitch(meta.pitch()));

        sound.playLocally(
            mcPitch, meta.volume() / 100f,
            meta.pos(),
            playDistSqr
        );
    }

    @Override
    public void playLocally(final NoteSound noteSound, float pitch, float volume, BlockPos pos, double playDistSqr) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null)
            return;

        final SoundEvent sound = noteSound.getByPreference(playDistSqr);

        if (playDistSqr > Mth.square(NoteSound.LOCAL_RANGE)) {
            minecraft.getSoundManager().play(new NoteSoundInstance(
                sound,
                INSTRUMENT_SOUND_SOURCE,
                volume, pitch,
                pos
            ));
        } else {
            minecraft.getSoundManager().play(new SimpleSoundInstance(
                sound.getLocation(),
                INSTRUMENT_SOUND_SOURCE,
                volume, pitch,
                SoundInstance.createUnseededRandom(),
                false, 0,

                Attenuation.NONE,
                0, 0, 0,
                true
            ));
        }
    }

    //#endregion


    //#region HeldNoteSound

    @Override
    public void startPlaying(HeldNoteSound sound, int notePitch, float volume, Entity initiator, BlockPos pos,
                             InitiatorID initiatorId, ResourceLocation instrumentId) {
        new HeldNoteSoundInstance(
            sound, Phase.ATTACK,
            notePitch, volume,
            initiator, pos,
            initiatorId, instrumentId
        ).queueAndAddInstance();
    }

    @Override
    public void playFromServer(HeldNoteSound sound, Optional<Integer> initiatorId, Optional<InitiatorID> oInitiatorId,
                               NoteSoundMetadata meta, HeldSoundPhase phase) {
        final Player localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null)
            return;

        final Level level = localPlayer.level();

        final InitiatorID _initiatorID = InitiatorID.getEither(initiatorId, oInitiatorId);

        if (initiatorId.isPresent()) {
            final Entity initiator = level.getEntity(initiatorId.get());

            HeldNoteSoundPlayedEvent.fire(
                new HeldNoteSoundPlayedEventArgs(initiator, sound, meta, phase, _initiatorID)
            );

            // Don't play sound for ourselves
            if (localPlayer.equals(initiator))
                return;
        }

        HeldNoteSoundPlayedEvent.fire(
            new HeldNoteSoundPlayedEventArgs(level, sound, meta, phase, _initiatorID)
        );

        switch (phase) {
            case ATTACK -> attackFromServer(sound, _initiatorID, meta);
            case RELEASE -> releaseFromServer(sound, _initiatorID, meta);
        }
    }

    private static void attackFromServer(HeldNoteSound sound, InitiatorID initiatorID, NoteSoundMetadata meta) {
        final ClientLevel level = Minecraft.getInstance().level;
        final Entity initiator = (level != null && initiatorID.type() == InitiatorID.Type.ENTITY)
            ? level.getEntity(Integer.parseInt(initiatorID.identifier()))
            : null;

        if (initiator != null) {
            // Play as an entity
            sound.startPlaying(
                meta.pitch(), meta.volume() / 100f,
                initiator,
                meta.instrumentId()
            );
        } else {
            // Play as other, or as an entity this client has not loaded
            sound.startPlaying(
                meta.pitch(), meta.volume() / 100f,
                meta.pos(),
                initiatorID, meta.instrumentId()
            );
        }
    }
    private static void releaseFromServer(HeldNoteSound sound, InitiatorID initiatorID, NoteSoundMetadata meta) {
        HeldNoteSounds.release(initiatorID, sound, meta.pitch());
    }

    //#endregion

}
