package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.animation;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteRing;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.held.HeldNoteRing;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.Optional;

/**
 * Animates a note that stays pressed while held
 */
@Environment(EnvType.CLIENT)
public class HeldNoteAnimationController extends NoteAnimationController {
    /**
     * The number of presses yet to be released
     */
    private int pressedCounter = 0;
    private boolean held = false;
    private AnimationState animationState = AnimationState.IDLE;

    private enum AnimationState {
        IDLE,
        /** Shrinking to the pressed size */
        PRESSING,
        /** Springing back to full size */
        RELEASING
    }

    private static final int RING_ADDITION_INTERVAL = 4;
    private float ringTicksAlive = 0;

    public HeldNoteAnimationController(double duration, double targetValue, NoteButton button) {
        super(duration, targetValue, button);
    }


    @Override
    protected void animateFrame(final double targetTime, final double deltaValue) {
        // Assuming the shape will always be a square
        if (animationState == AnimationState.RELEASING) {
            dSize += deltaValue * SCALE_FACTOR;
        } else {
            dSize -= deltaValue * SCALE_FACTOR;
        }

        updateButton();
    }

    @Override
    public void stop() {
        animationState = AnimationState.IDLE;
        super.stop();

        // Stay pressed until released
        if (held) {
            snapToPressedSize();
        }
    }

    private void snapToPressedSize() {
        final int size = (int)(button.instrumentScreen.getNoteSize() - initTargetValue);
        button.setWidth(size);
        button.setHeight(size);
        dSize = size;

        button.moveToCenter();
    }


    /**
     * Plays the press, staying pressed until {@link #playRelease released}
     */
    @Override
    public void play(final boolean isForeign) {
        pressedCounter++;
        held = true;
        animationState = AnimationState.PRESSING;
        super.play(isForeign);
    }
    /**
     * Plays the release once no other press is still holding the note
     */
    @Override
    public void playRelease(final boolean isForeign) {
        // Don't play release if already released
        if (!held)
            return;

        // In case pressed on top of a foreign/local player
        // and local/foreign player is still holding:
        foreign = !isForeign;

        pressedCounter = Math.max(0, pressedCounter - 1);
        if (pressedCounter > 0)
            return;

        held = false;
        animationState = AnimationState.RELEASING;

        super.play(foreign);
        snapToPressedSize();
    }

    /**
     * Keeps adding rings while the note is held, each following
     * the previous one and shaded slightly.
     *
     * @return A ring to add to the note at this frame, if any
     */
    @Override
    public Optional<NoteRing> ringForFrame(final float partialTick) {
        if (!held) {
            ringTicksAlive = 0;
            return Optional.empty();
        }

        ringTicksAlive += partialTick;
        if (ringTicksAlive <= RING_ADDITION_INTERVAL)
            return Optional.empty();

        ringTicksAlive = 0;
        return Optional.of(new HeldNoteRing(button, foreign, true));
    }

    @Override
    public boolean isPressed() {
        return held;
    }
    @Override
    public boolean isHeld() {
        return held;
    }
    @Override
    public boolean playsWhileHidden() {
        return true;
    }


    //#region Deprecated

    /**
     * @deprecated Use {@link #play(boolean)}.
     * Scheduled for removal after Minecraft 1.21.1.
     */
    @Deprecated(forRemoval = true)
    public void playHold(final boolean isForeign) {
        play(isForeign);
    }

    //#endregion
}
