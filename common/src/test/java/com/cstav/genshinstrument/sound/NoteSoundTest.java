package com.cstav.genshinstrument.sound;

import com.cstav.genshinstrument.sound.registrar.NoteSoundRegistrar;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NoteSoundTest {
    private static final int SOUND_COUNT = NoteSoundRegistrar.DEF_ROWS * NoteSoundRegistrar.DEF_COLUMNS;
    private static NoteSound[] sounds;

    @BeforeAll
    static void registerSounds() {
        final ResourceLocation location = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "note_sound_test");
        final NoteSound[] noteSounds = new NoteSound[SOUND_COUNT];

        for (int i = 0; i < SOUND_COUNT; i++) {
            noteSounds[i] = new NoteSound(i, location);
        }

        sounds = new NoteSoundRegistrar(location).register(noteSounds);
    }


    @Test
    void transposeWithinRange() {
        assertTransposed(5, 3, 8, 0);
        assertTransposed(5, -5, 0, 0);
    }

    @Test
    void transposeBelowFirstSoundWrapsDown() {
        assertTransposed(0, -1, SOUND_COUNT - 1, -1);
        assertTransposed(3, -SOUND_COUNT, 3, -1);
    }

    @Test
    void transposeAboveLastSoundWrapsUp() {
        assertTransposed(SOUND_COUNT - 1, 5, 4, 1);
        assertTransposed(0, SOUND_COUNT, 0, 1);
    }

    @Test
    void transposeBeyondOneOctaveHasNoSound() {
        final NoteSoundReuslt up = sounds[0].transpose(SOUND_COUNT * 2);
        assertNull(up.result());
        assertEquals(2, up.delta());

        final NoteSoundReuslt down = sounds[0].transpose(-SOUND_COUNT - 1);
        assertNull(down.result());
        assertEquals(-2, down.delta());
    }

    private static void assertTransposed(int from, int amount, int expectedIndex, int expectedDelta) {
        final NoteSoundReuslt result = sounds[from].transpose(amount);

        assertSame(sounds[expectedIndex], result.result());
        assertEquals(expectedDelta, result.delta());
    }


    @Test
    void pitchRange() {
        assertTrue(NoteSound.isPitchInRange(NoteSound.MIN_PITCH));
        assertTrue(NoteSound.isPitchInRange(0));
        assertTrue(NoteSound.isPitchInRange(NoteSound.MAX_PITCH));

        assertFalse(NoteSound.isPitchInRange(NoteSound.MIN_PITCH - 1));
        assertFalse(NoteSound.isPitchInRange(NoteSound.MAX_PITCH + 1));
    }

    @Test
    void clampPitch() {
        assertEquals(NoteSound.MAX_PITCH, NoteSound.clampPitch(NoteSound.MAX_PITCH + 5));
        assertEquals(NoteSound.MIN_PITCH, NoteSound.clampPitch(NoteSound.MIN_PITCH - 5));
        assertEquals(3, NoteSound.clampPitch(3));
    }

    @Test
    void pitchByNoteOffsetDoublesPerOctave() {
        assertEquals(1f, NoteSound.getPitchByNoteOffset(0), 1e-6);
        assertEquals(2f, NoteSound.getPitchByNoteOffset(12), 1e-6);
        assertEquals(.5f, NoteSound.getPitchByNoteOffset(-12), 1e-6);
    }
}
