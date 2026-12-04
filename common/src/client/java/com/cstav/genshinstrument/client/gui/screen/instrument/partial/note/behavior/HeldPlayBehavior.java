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

/**
 * A note whose sound is held until the note is released
 */
@Environment(EnvType.CLIENT)
public class HeldPlayBehavior implements NotePlayBehavior {
    private static final int RING_ADDITION_INTERVAL = 4;

    private HeldNoteSound heldSound;
    private boolean held = false;
    /**
     * The number of attack animations not yet released
     */
    private int pressedCounter = 0;
    private float ringTimeAlive = 0;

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

    public boolean isHeld() {
        return held;
    }
    public void setHeld(final boolean held) {
        this.held = held;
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
        playAttackAnimation(note, false);

        final InstrumentScreen screen = note.instrumentScreen;
        toHeldSound(note, sound).startPlaying(pitch, screen.volume(), screen.getInstrumentId());
    }
    @Override
    public void sendPlayPacket(final NoteButton note, final NoteSound sound, final int pitch) {
        sendPacket(note, toHeldSound(note, sound), pitch, HeldSoundPhase.ATTACK);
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

        final InitiatorID initiatorId = InitiatorID.fromEntity(Minecraft.getInstance().player);

        if (targetPitch) {
            HeldNoteSounds.release(initiatorId, heldSound, notePitch);
            sendPacket(note, heldSound, notePitch, HeldSoundPhase.RELEASE);
        } else {
            HeldNoteSounds.release(initiatorId, heldSound).stream()
                .map((soundInstance) -> soundInstance.notePitch)
                .distinct()
                .forEach((instPitch) -> sendPacket(note, heldSound, instPitch, HeldSoundPhase.RELEASE));
        }

        playReleaseAnimation(note, false);
    }

    protected void sendPacket(final NoteButton note, final HeldNoteSound sound, final int pitch, final HeldSoundPhase phase) {
        GIPacketHandler.sendToServer(new C2SHeldNoteSoundPacket(
            sound, note.getSoundMetadata(pitch),
            phase
        ));
    }


    @Override
    public boolean isPlaying(final NoteButton note) {
        return held;
    }

    public void playAttackAnimation(final NoteButton note, final boolean isForeign) {
        pressedCounter++;
        held = true;
        note.getRenderer().playNoteAnimation(isForeign);
    }
    public void playReleaseAnimation(final NoteButton note, final boolean isForeign) {
        pressedCounter = Math.max(0, pressedCounter - 1);

        final NoteButtonRenderer renderer = note.getRenderer();
        // In case pressed on top of a foreign/local player;
        // and local/foreign player is still holding.
        renderer.foreignPlaying = !isForeign;

        if (!releaseAnimationPlayable())
            return;

        held = false;
        renderer.playRelease();
    }

    /**
     * @return Whether no other press is still holding the note
     */
    public boolean releaseAnimationPlayable() {
        return pressedCounter == 0;
    }


    @Override
    public void playForeign(final NoteButton note, final InstrumentPlayedEventArgs<?> event) {
        if (!(event instanceof HeldNoteSoundPlayedEventArgs e))
            return;
        // Release is handled by releaseForeign
        if (e.phase == HeldSoundPhase.RELEASE)
            return;

        playAttackAnimation(note, true);
    }
    @Override
    public void releaseForeign(final NoteButton note) {
        // Don't play release if already released
        if (!held)
            return;

        playReleaseAnimation(note, true);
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

    /**
     * Keeps adding rings while the note is held
     */
    @Override
    public void onRender(final NoteButtonRenderer renderer, final float partialTick) {
        if (!held) {
            ringTimeAlive = 0;
            return;
        }

        ringTimeAlive += partialTick;
        if (ringTimeAlive > RING_ADDITION_INTERVAL) {
            renderer.addRing(true);
            ringTimeAlive = 0;
        }
    }
}
