package com.cstav.genshinstrument.util;

import com.cstav.genshinstrument.networking.packet.instrument.NoteSoundMetadata;
import com.cstav.genshinstrument.networking.packet.instrument.s2c.OpenInstrumentPacket;
import com.cstav.genshinstrument.networking.packet.instrument.util.HeldSoundPhase;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.cstav.genshinstrument.sound.held.InitiatorID;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * The client half of server-side classes' client-only methods, such as
 * {@link NoteSound#playLocally} or an S2C packet's handler.
 * <p>
 * Those methods keep their place in the API, but their bodies need client code,
 * which server-side classes cannot reference. They forward here instead.
 * Installed by the client initializer; there is none on a dedicated server.
 */
public abstract class ClientBridge {

    private static ClientBridge instance;

    public static void install(final ClientBridge bridge) {
        instance = bridge;
    }

    /**
     * @throws IllegalStateException if called on a dedicated server
     */
    public static ClientBridge get() {
        if (instance == null)
            throw new IllegalStateException("Client-only code was called without a client");

        return instance;
    }


    public abstract Level level();
    public abstract Player player();

    /**
     * @see LabelUtil#formatNoteName
     */
    public abstract boolean accurateNotes();

    /**
     * @see OpenInstrumentPacket
     */
    public abstract void openInstrumentScreen(ResourceLocation instrumentId);


    public abstract SoundEvent getByPreference(NoteSound sound, double playDistSqr);
    public abstract void playFromServer(NoteSound sound, Optional<Integer> initiatorID, NoteSoundMetadata meta);
    public abstract void playLocally(NoteSound sound, float pitch, float volume, BlockPos pos, double playDistSqr);

    public abstract void startPlaying(HeldNoteSound sound, int notePitch, float volume, Entity initiator, BlockPos pos,
                                      InitiatorID initiatorId, ResourceLocation instrumentId);
    public abstract void playFromServer(HeldNoteSound sound, Optional<Integer> initiatorId, Optional<InitiatorID> oInitiatorId,
                                        NoteSoundMetadata meta, HeldSoundPhase phase);

}
