package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.InstrumentScreen;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButtonRenderer;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.animation.HeldNoteAnimationController;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.animation.NoteAnimationController;
import com.cstav.genshinstrument.event.HeldNoteSoundPlayedEvent.HeldNoteSoundPlayedEventArgs;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent.InstrumentPlayedEventArgs;
import com.cstav.genshinstrument.networking.GIPacketHandler;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SHeldNoteSoundPacket;
import com.cstav.genshinstrument.networking.packet.instrument.util.HeldSoundPhase;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSounds;
import com.cstav.genshinstrument.sound.held.InitiatorID;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * A note whose sound is held until the note is released
 */
@Environment(EnvType.CLIENT)
public class HeldPlayBehavior implements INotePlayBehavior {
    private HeldNoteSound heldSound;

    public HeldPlayBehavior(final HeldNoteSound heldSound) {
        this.heldSound = heldSound;
    }


    public HeldNoteSound getHeldSound() {
        return heldSound;
    }
    public void setHeldSound(final HeldNoteSound heldSound) {
        this.heldSound = heldSound;
    }

    /**
     * @return The attack sound of the held sound
     */
    @Override
    public NoteSound getSound() {
        return heldSound.attack();
    }
    @Override
    public void setSound(final NoteSound sound) {
        GInstrumentMod.LOGGER.warn("Attempted to set the sound of a held note button; ignoring");
    }

    /**
     * @return The held sound of the given attack sound. It may be another note's,
     * as MIDI overflow plays the lowest/highest note's sound.
     */
    public HeldNoteSound toHeldSound(final NoteButton note, final NoteSound sound) {
        if (heldSound.attack().equals(sound))
            return heldSound;

        return note.instrumentScreen.notes().toHeldSound(sound).orElseThrow();
    }


    @Override
    public void playLocally(final NoteButton note, final NoteSound sound, final int pitch) {
        final InstrumentScreen screen = note.instrumentScreen;
        toHeldSound(note, sound).startPlaying(pitch, screen.volume(), screen.getInstrumentId());
    }
    @Override
    public void sendPlayPacket(final NoteButton note, final NoteSound sound, final int pitch) {
        sendHeldNotePacket(note, toHeldSound(note, sound), pitch, HeldSoundPhase.ATTACK);
    }

    @Override
    public void release(final NoteButton note) {
        release(note, note.getPitch(), false, heldSound);
    }

    /**
     * Releases the held sound of the local player
     * @param notePitch The note pitch to target
     * @param targetPitch Should only release the provided pitch?
     * @param heldSound The sound being released
     */
    public void release(final NoteButton note, final int notePitch, final boolean targetPitch, final HeldNoteSound heldSound) {
        note.unlockInput();

        if (targetPitch) {
            releaseSounds(note, notePitch, heldSound);
        } else {
            releaseSounds(note, heldSound);
        }

        note.playReleaseAnimation(false);
    }

    private void releaseSounds(final NoteButton note, final int notePitch, final HeldNoteSound heldSound) {
        final InitiatorID initiatorId = localInitiatorId();
        if (initiatorId == null)
            return;

        HeldNoteSounds.release(initiatorId, heldSound, notePitch);
        sendHeldNotePacket(note, heldSound, notePitch, HeldSoundPhase.RELEASE);
    }
    private void releaseSounds(final NoteButton note, final HeldNoteSound heldSound) {
        final InitiatorID initiatorId = localInitiatorId();
        if (initiatorId == null)
            return;

        HeldNoteSounds.release(initiatorId, heldSound).stream()
            .map((soundInstance) -> soundInstance.notePitch)
            .distinct()
            .forEach((instPitch) -> sendHeldNotePacket(note, heldSound, instPitch, HeldSoundPhase.RELEASE));
    }

    /**
     * @return The local player's initiator ID, or null if they already left the world;
     * in that case, ClientEvents#onLevelUnload releases all held sounds
     */
    private static @Nullable InitiatorID localInitiatorId() {
        final Player player = Minecraft.getInstance().player;
        return (player == null) ? null : InitiatorID.fromEntity(player);
    }

    protected void sendHeldNotePacket(final NoteButton note,
                                      final HeldNoteSound sound,
                                      final int pitch,
                                      final HeldSoundPhase phase) {
        GIPacketHandler.sendToServer(new C2SHeldNoteSoundPacket(
            sound, note.getSoundMetadata(pitch),
            phase
        ));
    }


    @Override
    public void playForeign(final NoteButton note, final InstrumentPlayedEventArgs<?> event) {
        if (!(event instanceof HeldNoteSoundPlayedEventArgs e))
            return;
        // Release is handled by releaseForeign
        if (e.phase == HeldSoundPhase.RELEASE)
            return;

        note.playNoteAnimation(true);
    }
    @Override
    public void releaseForeign(final NoteButton note) {
        note.playReleaseAnimation(true);
    }


    @Override
    public NoteAnimationController createAnimation(final NoteButton note) {
        // Halved because the press and release animations play separately,
        // unlike NoteAnimationController which does them at once
        return new HeldNoteAnimationController(
            NoteButtonRenderer.NOTE_DUR / 2, NoteButtonRenderer.NOTE_TARGET_VAL / 2,
            note
        );
    }
}
