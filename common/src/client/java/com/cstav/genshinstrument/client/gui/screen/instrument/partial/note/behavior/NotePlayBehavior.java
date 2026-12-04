package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButtonRenderer;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.animation.NoteAnimationController;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent.InstrumentPlayedEventArgs;
import com.cstav.genshinstrument.sound.NoteSound;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * How a single note button sounds and animates: tapped once ({@link TapPlayBehavior}),
 * or held until released ({@link HeldPlayBehavior}).
 * Every note has its own play behavior, so one instrument may mix both.
 */
@Environment(EnvType.CLIENT)
public interface NotePlayBehavior {
    /**
     * @return The sound identifying the note
     */
    NoteSound getSound();
    void setSound(NoteSound sound);

    /**
     * Plays the given sound for the local player
     */
    void playLocally(NoteButton note, NoteSound sound, int pitch);
    /**
     * Tells the server about the given sound being played
     */
    void sendPlayPacket(NoteButton note, NoteSound sound, int pitch);
    /**
     * Releases the note after it was played by the local player
     */
    void release(NoteButton note);

    boolean isPlaying(NoteButton note);


    /**
     * Shows the note being played by another player, if the event is of this play behavior's kind.
     * "Shared instrument screen".
     */
    void playForeign(NoteButton note, InstrumentPlayedEventArgs<?> event);
    /**
     * Shows the note being released by another player
     */
    default void releaseForeign(NoteButton note) {}


    NoteAnimationController createAnimation(NoteButton note);

    /**
     * Called every frame before the note renders
     */
    default void onRender(NoteButtonRenderer renderer, float partialTick) {}
}
