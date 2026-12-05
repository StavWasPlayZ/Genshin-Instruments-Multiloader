package com.cstav.genshinstrument.client.gui.screen.instrument.partial.note;

import com.cstav.genshinstrument.util.LabelUtil;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NoteNotationTest {

    @Test
    void readsAccidentalFromTheNoteName() {
        assertEquals(NoteNotation.NONE, NoteNotation.getNotation("C"));
        assertEquals(NoteNotation.FLAT, NoteNotation.getNotation("Db"));
        assertEquals(NoteNotation.DOUBLE_FLAT, NoteNotation.getNotation("Ebb"));
        assertEquals(NoteNotation.SHARP, NoteNotation.getNotation("F#"));
        assertEquals(NoteNotation.DOUBLE_SHARP, NoteNotation.getNotation("F##"));
        assertEquals(NoteNotation.NONE, NoteNotation.getNotation(""));
    }

    @Test
    void chordNamesHaveNoNotation() {
        assertEquals(NoteNotation.NONE, NoteNotation.getNotation("A#m"));
        assertEquals(NoteNotation.NONE, NoteNotation.getNotation("Bb7"));
    }

    @Test
    void everyScaleNoteHasANotation() {
        LabelUtil.NOTE_SCALES.forEach((root, scale) -> {
            for (final String note : scale) {
                // Chords are covered above
                if (note.endsWith("m") || note.endsWith("7"))
                    continue;

                final String accidental = note.substring(1);
                final NoteNotation expected = switch (accidental) {
                    case "" -> NoteNotation.NONE;
                    case "b" -> NoteNotation.FLAT;
                    case "bb" -> NoteNotation.DOUBLE_FLAT;
                    case "#" -> NoteNotation.SHARP;
                    case "##" -> NoteNotation.DOUBLE_SHARP;
                    default -> throw new AssertionError("Unexpected note " + note);
                };

                assertEquals(expected, NoteNotation.getNotation(note), note);
            }
        });
    }
}
