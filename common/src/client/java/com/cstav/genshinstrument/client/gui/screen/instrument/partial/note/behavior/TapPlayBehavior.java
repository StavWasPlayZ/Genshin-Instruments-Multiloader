package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButtonRenderer;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.animation.NoteAnimationController;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent.InstrumentPlayedEventArgs;
import com.cstav.genshinstrument.event.NoteSoundPlayedEvent.NoteSoundPlayedEventArgs;
import com.cstav.genshinstrument.networking.GIPacketHandler;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SNoteSoundPacket;
import com.cstav.genshinstrument.sound.NoteSound;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * A note that plays its sound once per press
 */
@Environment(EnvType.CLIENT)
public class TapPlayBehavior implements NotePlayBehavior {
    private NoteSound sound;

    public TapPlayBehavior(final NoteSound sound) {
        this.sound = sound;
    }

    @Override
    public NoteSound getSound() {
        return sound;
    }
    @Override
    public void setSound(final NoteSound sound) {
        this.sound = sound;
    }


    @Override
    public void playLocally(final NoteButton note, final NoteSound sound, final int pitch) {
        sound.playLocally(pitch, note.instrumentScreen.volume(), note.getSoundSourcePos());
    }
    @Override
    public void sendPlayPacket(final NoteButton note, final NoteSound sound, final int pitch) {
        GIPacketHandler.sendToServer(new C2SNoteSoundPacket(sound, note.getSoundMetadata(pitch)));
    }

    @Override
    public void release(final NoteButton note) {
        note.unlockInput();
    }

    @Override
    public boolean isPlaying(final NoteButton note) {
        return note.getRenderer().noteAnimation.isPlaying();
    }


    @Override
    public void playForeign(final NoteButton note, final InstrumentPlayedEventArgs<?> event) {
        if (event instanceof NoteSoundPlayedEventArgs) {
            note.playNoteAnimation(true);
        }
    }


    @Override
    public NoteAnimationController createAnimation(final NoteButton note) {
        return new NoteAnimationController(NoteButtonRenderer.NOTE_DUR, NoteButtonRenderer.NOTE_TARGET_VAL, note);
    }
}
