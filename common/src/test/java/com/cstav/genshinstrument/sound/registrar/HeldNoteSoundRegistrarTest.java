package com.cstav.genshinstrument.sound.registrar;

import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound.Phase;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HeldNoteSoundRegistrarTest {

    private static NoteSound[] sounds(final ResourceLocation location, final int count) {
        final NoteSound[] sounds = new NoteSound[count];

        for (int i = 0; i < count; i++) {
            sounds[i] = new NoteSound(i, location);
        }

        return sounds;
    }

    private static ResourceLocation location(final String path) {
        return ResourceLocation.fromNamespaceAndPath("genshinstrument_test", path);
    }


    @Test
    void registersEqualLengthSounds() {
        final ResourceLocation location = location("held_valid");

        final HeldNoteSound[] held = new HeldNoteSoundRegistrar(location)
            .attackBuilder((nsr) -> sounds(location, 3))
            .holdBuilder((nsr) -> sounds(location, 3))
            .register(1);

        assertEquals(3, held.length);
    }

    @Test
    void rejectsMismatchedLengths() {
        final ResourceLocation location = location("held_invalid");

        final HeldNoteSoundRegistrar registrar = new HeldNoteSoundRegistrar(location)
            .attackBuilder((nsr) -> sounds(location, 3))
            .holdBuilder((nsr) -> sounds(location, 2));

        assertThrows(AssertionError.class, () -> registrar.register(1));
    }

    @Test
    void rejectsEmptySounds() {
        final ResourceLocation location = location("held_empty");

        final HeldNoteSoundRegistrar registrar = new HeldNoteSoundRegistrar(location)
            .attackBuilder((nsr) -> sounds(location, 0))
            .holdBuilder((nsr) -> sounds(location, 0));

        assertThrows(AssertionError.class, () -> registrar.register(1));
    }

    @Test
    void rejectsMismatchedReleaseLength() {
        final ResourceLocation location = location("held_invalid_release");

        final HeldNoteSoundRegistrar registrar = new HeldNoteSoundRegistrar(location)
            .attackBuilder((nsr) -> sounds(location, 3))
            .holdBuilder((nsr) -> sounds(location, 3))
            .releaseBuilder((nsr) -> sounds(location, 2));

        assertThrows(AssertionError.class, () -> registrar.register(1));
    }


    @Test
    void pairsPhasesByIndex() {
        final ResourceLocation location = location("held_phases");
        final NoteSound[]
            attack = sounds(location, 2),
            hold = sounds(location, 2),
            release = sounds(location, 2);

        final HeldNoteSound[] held = new HeldNoteSoundRegistrar(location)
            .attackBuilder((nsr) -> attack)
            .holdBuilder((nsr) -> hold)
            .releaseBuilder((nsr) -> release)
            .register(1);

        for (int i = 0; i < held.length; i++) {
            assertEquals(location, held[i].baseSoundLocation());
            assertEquals(i, held[i].index());

            assertSame(attack[i], held[i].getSound(Phase.ATTACK));
            assertSame(hold[i], held[i].getSound(Phase.HOLD));
            assertSame(release[i], held[i].getSound(Phase.RELEASE));
        }

        assertArrayEquals(hold, HeldNoteSound.getSounds(held, Phase.HOLD));
        assertSame(held, HeldNoteSoundRegistrar.getSounds(location));
    }

    @Test
    void releaseIsOptional() {
        final ResourceLocation location = location("held_no_release");

        final HeldNoteSound[] held = new HeldNoteSoundRegistrar(location)
            .attackBuilder((nsr) -> sounds(location, 2))
            .holdBuilder((nsr) -> sounds(location, 2))
            .register(1);

        assertNull(held[0].release());
        assertNull(held[1].getSound(Phase.RELEASE));
    }

    @Test
    void phasesRegisterUnderSuffixedLocations() {
        final ResourceLocation location = location("held_suffixes");

        new HeldNoteSoundRegistrar(location)
            .buildSoundsForAll((nsr) -> nsr.register(sounds(location, 2)))
            .register(1);

        assertNotNull(NoteSoundRegistrar.getSounds(location.withSuffix("_attack")));
        assertNotNull(NoteSoundRegistrar.getSounds(location.withSuffix("_hold")));
        assertNotNull(NoteSoundRegistrar.getSounds(location.withSuffix("_release")));
    }


    @Test
    void paramsReachEverySound() {
        final ResourceLocation location = location("held_params");

        final HeldNoteSound[] held = new HeldNoteSoundRegistrar(location)
            .attackBuilder((nsr) -> sounds(location, 2))
            .holdBuilder((nsr) -> sounds(location, 2))
            .holdDelay(.25f)
            .chainedHoldDelay(.5f)
            .decays(4)
            .releaseFadeOut(.1f)
            .fullHoldFadeoutTime(8)
            .register(3);

        for (final HeldNoteSound sound : held) {
            assertEquals(3, sound.holdDuration());
            assertEquals(.25f, sound.holdDelay());
            assertEquals(.5f, sound.chainedHoldDelay());
            assertEquals(.25f, sound.decay(), 1e-6);
            assertEquals(.1f, sound.releaseFadeOut());
            assertEquals(8, sound.fullHoldFadeoutTime());
        }
    }

    @Test
    void paramsDefaultToNoDelayAndNoDecay() {
        final ResourceLocation location = location("held_defaults");

        final HeldNoteSound sound = new HeldNoteSoundRegistrar(location)
            .attackBuilder((nsr) -> sounds(location, 1))
            .holdBuilder((nsr) -> sounds(location, 1))
            .register(1)[0];

        assertEquals(0, sound.holdDelay());
        assertEquals(0, sound.chainedHoldDelay());
        assertEquals(-1, sound.decay());
        assertEquals(0, sound.releaseFadeOut());
        assertEquals(0, sound.fullHoldFadeoutTime());
    }
}
