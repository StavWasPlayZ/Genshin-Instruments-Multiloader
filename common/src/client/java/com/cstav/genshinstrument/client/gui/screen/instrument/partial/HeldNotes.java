package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.sound.held.HeldNoteSoundInstance;
import com.cstav.genshinstrument.sound.held.HeldNoteSounds;
import com.cstav.genshinstrument.sound.held.InitiatorID;
import com.cstav.genshinstrument.event.ClientEvents;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * Releases the held notes of an instrument when their players stop playing
 */
@Environment(EnvType.CLIENT)
public class HeldNotes {
    private final InstrumentScreen screen;

    public HeldNotes(final InstrumentScreen screen) {
        this.screen = screen;
    }

    /**
     * Releases every held sound of the local player, telling the server about it.
     * Called when the instrument closes.
     */
    public void releaseAll() {
        final InstrumentNotes notes = screen.notes();
        if (!notes.hasHeldNotes())
            return;

        final Player player = Minecraft.getInstance().player;
        // Already left the world; ClientEvents#onLevelUnload releases all held sounds
        if (player == null)
            return;

        HeldNoteSounds.getUnique(
            HeldNoteSounds.release(InitiatorID.fromEntity(player))
        ).forEach((sound) ->
            // The server only knows about the release if told
            HeldNoteSounds.notifyRelease(
                sound,
                notes.byHeldSound(sound.heldSoundContainer, sound.notePitch)
                    .map(NoteButton::getIdentifier)
                    .orElse(null)
            )
        );
    }

    /**
     * Lifts the note that played the provided foreign sound,
     * for when its player stopped playing without releasing it.
     *
     * @see ClientEvents#onOpenStateChanged
     */
    public void releaseForeign(final HeldNoteSoundInstance sound) {
        // Not found when played on another instrument
        screen.notes().byHeldSound(sound.heldSoundContainer, sound.notePitch)
            .ifPresent((note) -> note.getPlayBehavior().releaseForeign(note));
    }
}
