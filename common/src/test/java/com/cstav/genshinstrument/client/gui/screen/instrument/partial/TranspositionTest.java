package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.sound.NoteSound;
import net.minecraft.client.input.KeyEvent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TranspositionTest {
    private static final int UP_KEY = 1, DOWN_KEY = 2, OTHER_KEY = 3;

    private static KeyEvent key(final int key) {
        return new KeyEvent(key, 0, 0, false);
    }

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

        assertTrue(transposition.keyPressed(key(UP_KEY)));
        assertEquals(3, transposition.getPitch());
        assertTrue(transposition.isTransposed());

        assertTrue(transposition.keyReleased(key(UP_KEY)));
        assertEquals(2, transposition.getPitch());
        assertFalse(transposition.isTransposed());

        assertTrue(transposition.keyPressed(key(DOWN_KEY)));
        assertEquals(1, transposition.getPitch());
    }

    @Test
    void holdingATransposeKeyDoesNotStack() {
        final Transposition transposition = new TestTransposition(0);
        transposition.resetPitch();

        assertTrue(transposition.keyPressed(key(UP_KEY)));
        // Key repeat, or the other transpose key
        assertFalse(transposition.keyPressed(key(UP_KEY)));
        assertFalse(transposition.keyPressed(key(DOWN_KEY)));

        assertEquals(1, transposition.getPitch());
    }

    @Test
    void eitherTransposeKeyResets() {
        final Transposition transposition = new TestTransposition(0);
        transposition.resetPitch();

        transposition.keyPressed(key(UP_KEY));
        assertTrue(transposition.keyReleased(key(DOWN_KEY)));
        assertEquals(0, transposition.getPitch());
    }

    @Test
    void ignoresOtherKeys() {
        final Transposition transposition = new TestTransposition(0);

        assertFalse(transposition.keyPressed(key(OTHER_KEY)));
        assertFalse(transposition.keyReleased(key(UP_KEY)));

        transposition.keyPressed(key(UP_KEY));
        assertFalse(transposition.keyReleased(key(OTHER_KEY)));
        assertTrue(transposition.isTransposed());

        assertTrue(transposition.isTransposeKey(key(DOWN_KEY)));
        assertFalse(transposition.isTransposeKey(key(OTHER_KEY)));
    }

    @Test
    void listenersSeeTheNewState() {
        final Transposition transposition = new TestTransposition(0);
        final List<String> calls = new ArrayList<>();
        transposition.addListener((t) -> calls.add(t.getPitch() + ":" + t.isTransposed()));

        transposition.resetPitch();
        transposition.keyPressed(key(DOWN_KEY));
        transposition.keyReleased(key(DOWN_KEY));

        assertEquals(List.of("0:false", "-1:true", "0:false"), calls);
    }

    @Test
    void fixedPitchIgnoresChangesButConsumesKeys() {
        final Transposition transposition = new TestTransposition(0, true);
        final List<Integer> calls = new ArrayList<>();
        transposition.addListener((t) -> calls.add(t.getPitch()));

        transposition.setPitch(5);
        assertTrue(transposition.keyPressed(key(UP_KEY)));

        assertEquals(0, transposition.getPitch());
        assertTrue(transposition.isTransposed());
        assertTrue(calls.isEmpty());

        assertTrue(transposition.keyReleased(key(UP_KEY)));
        assertFalse(transposition.isTransposed());
    }


    /**
     * Swaps the keybindings, which need a running client, for fixed keys
     */
    private static class TestTransposition extends Transposition {
        TestTransposition(final int defaultPitch) {
            this(defaultPitch, false);
        }
        TestTransposition(final int defaultPitch, final boolean fixed) {
            super(() -> defaultPitch, fixed);
        }

        @Override
        protected boolean isUpKey(final KeyEvent event) {
            return event.key() == UP_KEY;
        }
        @Override
        protected boolean isDownKey(final KeyEvent event) {
            return event.key() == DOWN_KEY;
        }
    }
}
