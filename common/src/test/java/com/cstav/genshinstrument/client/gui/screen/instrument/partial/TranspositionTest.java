package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.sound.NoteSound;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TranspositionTest {
    private static final int UP_KEY = 1, DOWN_KEY = 2, OTHER_KEY = 3;

    @Test
    void resetsToTheDefaultPitch() {
        final Transposition transposition = new TestTransposition(4);
        transposition.resetPitch();

        assertEquals(4, transposition.getPitch());
    }

    @Test
    void clampsThePitch() {
        final Transposition transposition = new TestTransposition(0);

        transposition.setPitch(NoteSound.MAX_PITCH + 5);
        assertEquals(NoteSound.MAX_PITCH, transposition.getPitch());

        transposition.setPitch(NoteSound.MIN_PITCH - 5);
        assertEquals(NoteSound.MIN_PITCH, transposition.getPitch());
    }

    @Test
    void tracksTheTransposeOffset() {
        final Transposition transposition = new TestTransposition(0);
        assertEquals(0, transposition.getTransposeOffset());

        transposition.transposeUp();
        assertEquals(1, transposition.getTransposeOffset());

        transposition.resetTransposition();
        transposition.transposeDown();
        assertEquals(-1, transposition.getTransposeOffset());

        transposition.resetTransposition();
        assertEquals(0, transposition.getTransposeOffset());
    }

    @Test
    void transposeKeysShiftUntilReleased() {
        final Transposition transposition = new TestTransposition(2);
        transposition.resetPitch();

        assertTrue(transposition.keyPressed(UP_KEY, 0));
        assertEquals(3, transposition.getPitch());
        assertTrue(transposition.isTransposed());

        assertTrue(transposition.keyReleased(UP_KEY, 0));
        assertEquals(2, transposition.getPitch());
        assertFalse(transposition.isTransposed());

        assertTrue(transposition.keyPressed(DOWN_KEY, 0));
        assertEquals(1, transposition.getPitch());
    }

    @Test
    void holdingATransposeKeyDoesNotStack() {
        final Transposition transposition = new TestTransposition(0);
        transposition.resetPitch();

        assertTrue(transposition.keyPressed(UP_KEY, 0));
        // Key repeat, or the other transpose key
        assertFalse(transposition.keyPressed(UP_KEY, 0));
        assertFalse(transposition.keyPressed(DOWN_KEY, 0));

        assertEquals(1, transposition.getPitch());
    }

    @Test
    void eitherTransposeKeyResets() {
        final Transposition transposition = new TestTransposition(0);
        transposition.resetPitch();

        transposition.keyPressed(UP_KEY, 0);
        assertTrue(transposition.keyReleased(DOWN_KEY, 0));
        assertEquals(0, transposition.getPitch());
    }

    @Test
    void ignoresOtherKeys() {
        final Transposition transposition = new TestTransposition(0);

        assertFalse(transposition.keyPressed(OTHER_KEY, 0));
        assertFalse(transposition.keyReleased(UP_KEY, 0));

        transposition.keyPressed(UP_KEY, 0);
        assertFalse(transposition.keyReleased(OTHER_KEY, 0));
        assertTrue(transposition.isTransposed());

        assertTrue(transposition.isTransposeKey(DOWN_KEY, 0));
        assertFalse(transposition.isTransposeKey(OTHER_KEY, 0));
    }

    @Test
    void listenersSeeTheNewState() {
        final Transposition transposition = new TestTransposition(0);
        final List<String> calls = new ArrayList<>();
        transposition.addListener((t) -> calls.add(t.getPitch() + ":" + t.isTransposed()));

        transposition.resetPitch();
        transposition.keyPressed(DOWN_KEY, 0);
        transposition.keyReleased(DOWN_KEY, 0);

        assertEquals(List.of("0:false", "-1:true", "0:false"), calls);
    }

    @Test
    void fixedPitchIgnoresChangesButConsumesKeys() {
        final Transposition transposition = new TestTransposition(0, true);
        final List<Integer> calls = new ArrayList<>();
        transposition.addListener((t) -> calls.add(t.getPitch()));

        transposition.setPitch(5);
        assertTrue(transposition.keyPressed(UP_KEY, 0));

        assertEquals(0, transposition.getPitch());
        assertTrue(transposition.isTransposed());
        assertTrue(calls.isEmpty());

        assertTrue(transposition.keyReleased(UP_KEY, 0));
        assertFalse(transposition.isTransposed());
    }


    /**
     * Swaps the keybindings, which need a running client, for fixed key codes
     */
    private static class TestTransposition extends Transposition {
        TestTransposition(final int defaultPitch) {
            this(defaultPitch, false);
        }
        TestTransposition(final int defaultPitch, final boolean fixed) {
            super(() -> defaultPitch, fixed);
        }

        @Override
        protected boolean isUpKey(final int keyCode, final int scanCode) {
            return keyCode == UP_KEY;
        }
        @Override
        protected boolean isDownKey(final int keyCode, final int scanCode) {
            return keyCode == DOWN_KEY;
        }
    }
}
