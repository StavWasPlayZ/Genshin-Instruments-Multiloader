package com.cstav.genshinstrument.sound.registrar;

import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HeldNoteSoundRegistrarTest {

    private static NoteSound[] sounds(final ResourceLocation location, final int count) {
        final NoteSound[] sounds = new NoteSound[count];

        for (int i = 0; i < count; i++) {
            sounds[i] = new NoteSound(i, location);
        }

        return sounds;
    }


    @Test
    void registersEqualLengthSounds() {
        final ResourceLocation location = new ResourceLocation("genshinstrument_test", "held_valid");

        final HeldNoteSound[] held = new HeldNoteSoundRegistrar(location)
            .attackBuilder((nsr) -> sounds(location, 3))
            .holdBuilder((nsr) -> sounds(location, 3))
            .register(1);

        assertEquals(3, held.length);
    }

    @Test
    void rejectsMismatchedLengths() {
        final ResourceLocation location = new ResourceLocation("genshinstrument_test", "held_invalid");

        final HeldNoteSoundRegistrar registrar = new HeldNoteSoundRegistrar(location)
            .attackBuilder((nsr) -> sounds(location, 3))
            .holdBuilder((nsr) -> sounds(location, 2));

        assertThrows(AssertionError.class, () -> registrar.register(1));
    }
}
