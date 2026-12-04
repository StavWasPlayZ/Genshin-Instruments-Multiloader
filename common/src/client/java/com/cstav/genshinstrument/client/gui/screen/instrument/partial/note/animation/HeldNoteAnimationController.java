package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.animation;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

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
    private boolean releasing = false;

    public HeldNoteAnimationController(double duration, double targetValue, NoteButton button) {
        super(duration, targetValue, button);
    }


    @Override
    protected void animateFrame(final double targetTime, final double deltaValue) {
        // Assuming the shape will always be a square
        if (releasing) {
            dSize += deltaValue * SCALE_FACTOR;
        } else {
            dSize -= deltaValue * SCALE_FACTOR;
        }

        updateButton();
    }

    @Override
    protected void resetAnimation() {
        super.resetAnimation();

        // The release springs back from the pressed size
        if (releasing) {
            shrink();
        }
    }

    @Override
    public void stop() {
        super.stop();

        // Stay pressed until released
        if (held) {
            shrink();
        }
    }

    private void shrink() {
        final int size = (int)(button.instrumentScreen.getNoteSize() - targetValue);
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
        releasing = false;
        super.play(isForeign);
    }
    /**
     * Plays the release once no other press is still holding the note
     */
    @Override
    public void playRelease(final boolean isForeign) {
        pressedCounter = Math.max(0, pressedCounter - 1);
        if (pressedCounter > 0)
            return;

        held = false;
        releasing = true;
        super.play(isForeign);
    }

    @Override
    public boolean isPressed() {
        return held;
    }
    @Override
    public boolean isHeld() {
        return held;
    }


    //#region Deprecated

    /**
     * @deprecated Use {@link #play(boolean)}
     */
    @Deprecated
    public void playHold(final boolean isForeign) {
        play(isForeign);
    }

    //#endregion
}
