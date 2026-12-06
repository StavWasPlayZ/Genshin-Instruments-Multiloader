package com.cstav.genshinstrument.util;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class LabelUtilTest {
    private static final String[] LAYOUT = {"C", "D", "E", "F", "G", "A", "B"};

    @Test
    void everyScaleHasOneNotePerSemitone() {
        assertEquals(12, LabelUtil.NOTES_PER_SCALE);

        LabelUtil.NOTE_SCALES.forEach((root, scale) -> {
            assertEquals(LabelUtil.NOTES_PER_SCALE, scale.length, root);
            assertEquals(root, scale[0]);
        });
    }

    @Test
    void layoutNotesHaveScales() {
        for (final String note : LAYOUT) {
            assertTrue(LabelUtil.NOTE_SCALES.containsKey(note), note);
        }
    }


    @Test
    void noteNameFollowsTheOffsetsScale() {
        assertEquals("C", LabelUtil.getNoteName(0, LAYOUT, 0));
        assertEquals("E", LabelUtil.getNoteName(0, LAYOUT, 2));
        assertEquals("B", LabelUtil.getNoteName(0, LAYOUT, 6));
    }

    @Test
    void offsetWrapsAroundTheLayout() {
        assertEquals("C", LabelUtil.getNoteName(0, LAYOUT, 7));
        assertEquals("D", LabelUtil.getNoteName(0, LAYOUT, 15));
    }

    @Test
    void pitchShiftsBySemitones() {
        assertEquals("Db", LabelUtil.getNoteName(1, LAYOUT, 0));
        assertEquals("F#", LabelUtil.getNoteName(2, LAYOUT, 2));
        assertEquals("B", LabelUtil.getNoteName(-1, LAYOUT, 0));
        assertEquals("C", LabelUtil.getNoteName(12, LAYOUT, 0));
        assertEquals("C", LabelUtil.getNoteName(-12, LAYOUT, 0));
        assertEquals("B", LabelUtil.getNoteName(-13, LAYOUT, 0));
    }


    @Test
    void formatsAccidentals() {
        assertEquals("C", LabelUtil.formatNoteName("C", false));
        assertEquals("F♯", LabelUtil.formatNoteName("F#", false));
        assertEquals("C×", LabelUtil.formatNoteName("C##", false));
        assertEquals("B♭", LabelUtil.formatNoteName("Bb", false));
        assertEquals("E♭♭", LabelUtil.formatNoteName("Ebb", false));
        assertEquals("A♯m", LabelUtil.formatNoteName("A#m", false));
        assertEquals("", LabelUtil.formatNoteName("", false));
    }

    @Test
    void convertsToDoReMi() {
        assertDoReMi("do", "", LabelUtil.toDoReMi("C"));
        assertDoReMi("ti", "b", LabelUtil.toDoReMi("Bb"));
        assertDoReMi("so", "##", LabelUtil.toDoReMi("G##"));
        assertDoReMi("la", "m", LabelUtil.toDoReMi("Am"));

        assertEquals(Component.empty(), LabelUtil.toDoReMi(""));
    }

    private static void assertDoReMi(final String solfege, final String accidental, final Component component) {
        final TranslatableContents contents = assertInstanceOf(TranslatableContents.class, component.getContents());
        assertEquals(LabelUtil.TRANSLATABLE_PATH + solfege, contents.getKey());

        // Since 1.21, appending an empty string adds no sibling
        final String suffix = component.getSiblings().stream()
            .map(Component::getString)
            .collect(Collectors.joining());
        assertEquals(accidental, suffix);
    }
}
