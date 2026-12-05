package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButtonRenderer;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.label.NoteLabelSupplier;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior.HeldPlayBehavior;
import com.cstav.genshinstrument.client.gui.screen.options.instrument.partial.InstrumentOptionsScreen;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteButtonIdentifier;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteGridButtonIdentifier;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import sun.misc.Unsafe;

import java.lang.reflect.Field;
import java.util.Optional;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.*;

class InstrumentNotesTest {
    private static final Identifier LOCATION = Identifier.fromNamespaceAndPath("genshinstrument_test", "instrument_notes");

    private static final NoteSound[] SOUNDS = sounds(0, 4), OTHER_SOUNDS = sounds(10, 4);
    private static final HeldNoteSound[] HELD_SOUNDS = heldSounds(20, 2), OTHER_HELD_SOUNDS = heldSounds(30, 2);


    /**
     * Screens read {@link Minecraft#getInstance()}'s font on construction (since 26.1).
     * An empty, never-initialised instance is enough for that.
     */
    @BeforeAll
    static void installBlankMinecraft() throws ReflectiveOperationException {
        final Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        setMinecraft(((Unsafe) unsafeField.get(null)).allocateInstance(Minecraft.class));
    }

    @AfterAll
    static void removeBlankMinecraft() throws ReflectiveOperationException {
        setMinecraft(null);
    }

    private static void setMinecraft(final Object minecraft) throws ReflectiveOperationException {
        final Field instance = Minecraft.class.getDeclaredField("instance");
        instance.setAccessible(true);
        instance.set(null, minecraft);
    }


    @Test
    void tappedAndHeldNotesCountSlotsSeparately() {
        final InstrumentNotes notes = mixedKit().notes();

        notes.setSounds(OTHER_SOUNDS);
        notes.setHeldSounds(OTHER_HELD_SOUNDS);

        // tap, held, tap, held
        assertSame(OTHER_SOUNDS[0], note(notes, 0).getSound());
        assertSame(OTHER_HELD_SOUNDS[0], held(note(notes, 1)).getHeldSound());
        assertSame(OTHER_SOUNDS[1], note(notes, 2).getSound());
        assertSame(OTHER_HELD_SOUNDS[1], held(note(notes, 3)).getHeldSound());
    }

    @Test
    void settingSoundsLeavesTheOtherKindAlone() {
        final InstrumentNotes notes = mixedKit().notes();

        notes.setSounds(OTHER_SOUNDS);
        assertSame(HELD_SOUNDS[0], held(note(notes, 1)).getHeldSound());

        notes.setHeldSounds(OTHER_HELD_SOUNDS);
        assertSame(OTHER_SOUNDS[0], note(notes, 0).getSound());
    }

    @Test
    void heldSoundsRoundTripBySlot() {
        final InstrumentNotes notes = mixedKit().notes();
        assertArrayEquals(HELD_SOUNDS, notes.getHeldSounds());
    }

    @Test
    void heldNotesAreIdentifiedByTheirAttack() {
        final InstrumentNotes notes = mixedKit().notes();

        assertTrue(notes.hasHeldNotes());
        assertSame(note(notes, 1), notes.bySound(HELD_SOUNDS[0].attack(), 0).orElseThrow());
        assertSame(HELD_SOUNDS[1], notes.toHeldSound(HELD_SOUNDS[1].attack()).orElseThrow());
        assertTrue(notes.toHeldSound(SOUNDS[0]).isEmpty());
    }

    @Test
    void heldSoundLookupSkipsTappedNotes() {
        final InstrumentNotes notes = mixedKit().notes();

        assertSame(note(notes, 3), notes.byHeldSound(HELD_SOUNDS[1], 0).orElseThrow());
        assertTrue(notes.byHeldSound(OTHER_HELD_SOUNDS[0], 0).isEmpty());
    }

    @Test
    void identifierLookupWinsOverSound() {
        final InstrumentNotes notes = mixedKit().notes();

        final Optional<NoteButtonIdentifier> id = Optional.of(new NoteGridButtonIdentifier(0, 2));
        assertSame(note(notes, 2), notes.find(id, SOUNDS[0], 0).orElseThrow());
        assertSame(note(notes, 0), notes.find(Optional.empty(), SOUNDS[0], 0).orElseThrow());
    }

    @Test
    void pitchOnlyMattersWhenIdentifyingByPitch() {
        final InstrumentNotes notes = new TestScreen((screen, factory) -> {
            factory.tap(new TestNote(screen, SOUNDS[0], 0, 0));
            factory.tap(new TestNote(screen, SOUNDS[0], 1, 3));
        }).notes();

        assertSame(note(notes, 0), notes.bySound(SOUNDS[0], 3).orElseThrow());

        notes.setIdentifyByPitch(true);
        assertSame(note(notes, 1), notes.bySound(SOUNDS[0], 3).orElseThrow());
        assertTrue(notes.bySound(SOUNDS[0], 5).isEmpty());
    }

    @Test
    void tappedOnlyInstrumentHasNoHeldNotes() {
        final InstrumentNotes notes = new TestScreen((screen, factory) ->
            factory.tap(new TestNote(screen, SOUNDS[0], 0, 0))
        ).notes();

        assertFalse(notes.hasHeldNotes());
    }

    @Test
    void notesAreAddedOnce() {
        final TestScreen screen = mixedKit();
        assertSame(screen.notes(), screen.notes());
        assertEquals(4, screen.notes().size());
    }


    /**
     * Tapped and held pads, alternating
     */
    private static TestScreen mixedKit() {
        return new TestScreen((screen, factory) -> {
            factory.tap(new TestNote(screen, SOUNDS[0], 0, 0));
            factory.held(new TestNote(screen, SOUNDS[3], 1, 0), HELD_SOUNDS[0]);
            factory.tap(new TestNote(screen, SOUNDS[1], 2, 0));
            factory.held(new TestNote(screen, SOUNDS[3], 3, 0), HELD_SOUNDS[1]);
        });
    }

    private static NoteButton note(final InstrumentNotes notes, final int index) {
        return notes.stream().skip(index).findFirst().orElseThrow();
    }
    private static HeldPlayBehavior held(final NoteButton note) {
        return (HeldPlayBehavior) note.getPlayBehavior();
    }


    private static NoteSound[] sounds(final int firstIndex, final int count) {
        final NoteSound[] sounds = new NoteSound[count];
        for (int i = 0; i < count; i++) {
            sounds[i] = new NoteSound(firstIndex + i, LOCATION);
        }

        return sounds;
    }
    private static HeldNoteSound[] heldSounds(final int firstIndex, final int count) {
        final HeldNoteSound[] sounds = new HeldNoteSound[count];
        for (int i = 0; i < count; i++) {
            final int index = firstIndex + i * 2;
            sounds[i] = new HeldNoteSound(LOCATION, index,
                new NoteSound(index, LOCATION), new NoteSound(index + 1, LOCATION), null,
                1, 0, 0, 0, 0, 0
            );
        }

        return sounds;
    }


    private static class TestScreen extends InstrumentScreen {
        private static final IInstrumentDefaults DEFAULTS = new IInstrumentDefaults() {
            @Override
            public int pitch() {
                return 0;
            }
            @Override
            public double volume() {
                return 1;
            }
        };

        private final BiConsumer<InstrumentScreen, NoteFactory> noteAdder;

        TestScreen(final BiConsumer<InstrumentScreen, NoteFactory> noteAdder) {
            super(LOCATION, DEFAULTS);
            this.noteAdder = noteAdder;
        }

        @Override
        protected void addNotes(final NoteFactory notes) {
            noteAdder.accept(this, notes);
        }

        @Override
        protected IInstrumentLayout createLayout() {
            return (screen) -> 0;
        }

        @Override
        public int getNoteSize() {
            return 10;
        }

        @Override
        protected InstrumentOptionsScreen createOptionsScreen() {
            return null;
        }
    }

    private static class TestNote extends NoteButton {
        private final int column;

        TestNote(final InstrumentScreen screen, final NoteSound sound, final int column, final int pitch) {
            super(sound, NoteLabelSupplier.EMPTY, screen, pitch);
            this.column = column;
        }

        @Override
        public NoteButtonIdentifier getIdentifier() {
            return new NoteGridButtonIdentifier(0, column);
        }

        @Override
        public int getNoteOffset() {
            return column;
        }

        @Override
        protected NoteButtonRenderer initNoteRenderer() {
            return null;
        }
    }
}
