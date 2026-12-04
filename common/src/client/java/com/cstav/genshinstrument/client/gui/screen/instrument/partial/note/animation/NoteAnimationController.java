package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.animation;

import com.cstav.genshinstrument.client.AnimationController;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteRing;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.Optional;

@Environment(EnvType.CLIENT)
public class NoteAnimationController extends AnimationController {
    protected final static double SCALE_FACTOR = 1.5;

    /** The size of this button in double */
    protected double dSize;
    protected NoteButton button;
    /** Whether the note shows as played by another player */
    protected boolean foreign = false;

    public NoteAnimationController(double duration, double targetValue, final NoteButton button) {
        super(duration, targetValue);
        this.button = button;
    }


    @Override
    protected void animateFrame(final double targetTime, final double deltaValue) {
        // Assuming the shape will always be a square
        if (getAnimTime() > targetTime / 2) {
            dSize += deltaValue * SCALE_FACTOR;
        } else {
            dSize -= deltaValue * SCALE_FACTOR;
        }

        updateButton();
    }
    protected void updateButton() {
        final int size = (int)dSize;
        button.setWidth(size);
        button.setHeight(size);

        button.moveToCenter();
    }

    @Override
    protected void resetAnimation() {
        super.resetAnimation();

        button.setWidth(button.instrumentScreen.getNoteSize());
        button.setHeight(button.instrumentScreen.getNoteSize());
        dSize = button.instrumentScreen.getNoteSize();

        button.setPosition(button.getInitX(), button.getInitY());
    }
    
    public void play(final boolean isForeign) {
        foreign = isForeign;
        play();
        if (isForeign) {
            targetValue /= 1.75f;
        }
    }

    /**
     * Plays the release of a note that stays pressed while held.
     * A tapped note springs back on its own.
     */
    public void playRelease(final boolean isForeign) {}

    /**
     * @param partialTick The time passed since the last frame
     * @return A ring to add to the note at this frame, if any
     */
    public Optional<NoteRing> ringForFrame(final float partialTick) {
        return Optional.empty();
    }

    /**
     * @return Whether the note shows as pressed
     */
    public boolean isPressed() {
        return isPlaying();
    }
    /**
     * @return Whether the note stays pressed until released
     */
    public boolean isHeld() {
        return false;
    }
    /**
     * @return Whether this animation must still be played while the instrument is hidden.
     * @implNote Should be `true` for notes whose animation still needs to be played for sync reasons
     */
    public boolean playsWhileHidden() {
        return false;
    }
    /**
     * @return Whether the note shows as played by another player
     */
    public boolean isForeign() {
        return foreign;
    }
}
