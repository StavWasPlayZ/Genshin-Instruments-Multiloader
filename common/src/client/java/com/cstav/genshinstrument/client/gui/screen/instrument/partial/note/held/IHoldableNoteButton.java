package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.held;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior.HeldPlayBehavior;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * @deprecated A note is held when it has a {@link HeldPlayBehavior}; see {@link NoteButton#getPlayBehavior()}
 */
@Deprecated
@Environment(EnvType.CLIENT)
public interface IHoldableNoteButton {
    default NoteButton asNoteBtn() {
        return (NoteButton) this;
    }
    default HeldPlayBehavior heldBehavior() {
        return (HeldPlayBehavior) asNoteBtn().getPlayBehavior();
    }

    default boolean isHeld() {
        return heldBehavior().isHeld();
    }
    default void setHeld(final boolean held) {
        heldBehavior().setHeld(held);
    }

    default HeldNoteSound getHeldNoteSound() {
        return heldBehavior().getHeldSound();
    }
    default void setHeldNoteSound(final HeldNoteSound sound) {
        heldBehavior().setHeldSound(sound);
    }

    default boolean releaseAnimationPlayable() {
        return heldBehavior().releaseAnimationPlayable();
    }

    default void releaseHeld(int notePitch, boolean targetPitch, HeldNoteSound heldSound) {
        heldBehavior().release(asNoteBtn(), notePitch, targetPitch, heldSound);
    }
    default void releaseHeld(int notePitch, boolean targetPitch) {
        releaseHeld(notePitch, targetPitch, getHeldNoteSound());
    }
    default void releaseHeld(boolean targetPitch) {
        releaseHeld(asNoteBtn().getPitch(), targetPitch);
    }

    default void playAttackAnimation(final boolean isForeign) {
        heldBehavior().playAttackAnimation(asNoteBtn(), isForeign);
    }
    default void playReleaseAnimation(final boolean isForeign) {
        heldBehavior().playReleaseAnimation(asNoteBtn(), isForeign);
    }

    default HeldNoteSound toHeldSound(NoteSound noteSound) {
        return heldBehavior().toHeldSound(asNoteBtn(), noteSound);
    }
}
