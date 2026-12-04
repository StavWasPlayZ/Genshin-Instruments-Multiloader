package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.label.NoteLabelSupplier;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.behavior.HeldPlayBehavior;
import com.cstav.genshinstrument.networking.buttonidentifier.NoteButtonIdentifier;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.sound.held.HeldNoteSound;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The note buttons of an instrument, their keys, and their lookups.
 * <p>
 * Every note has a sound slot: its index in the sound arrays given to {@link #setSounds} (tapped notes)
 * and {@link #setHeldSounds} (held notes). Tapped and held notes count their slots separately.
 */
@Environment(EnvType.CLIENT)
public class InstrumentNotes implements Iterable<NoteButton> {
    private final List<Entry> entries = new ArrayList<>();
    private final List<NoteButton> notes = new ArrayList<>();
    private final Map<Key, NoteButton> keyMap = new LinkedHashMap<>();

    private boolean identifyByPitch = false;

    private record Entry(NoteButton note, int soundSlot) {}


    /**
     * @param key The key playing the note, or null for none
     * @param soundSlot The index of the note's sound in the arrays given to
     * {@link #setSounds} or {@link #setHeldSounds}, by its play behavior
     */
    public void add(final NoteButton note, @Nullable final Key key, final int soundSlot) {
        entries.add(new Entry(note, soundSlot));
        notes.add(note);

        if (key != null) {
            keyMap.put(key, note);
        }
    }


    @Override
    public @NotNull Iterator<NoteButton> iterator() {
        return Collections.unmodifiableList(notes).iterator();
    }
    public Stream<NoteButton> stream() {
        return notes.stream();
    }
    public int size() {
        return notes.size();
    }

    /**
     * @return The notes played by keys, by their key
     */
    public Map<Key, NoteButton> keyMap() {
        return Collections.unmodifiableMap(keyMap);
    }

    public boolean hasHeldNotes() {
        return stream().anyMatch((note) -> note.getPlayBehavior() instanceof HeldPlayBehavior);
    }


    //#region Lookups

    public Optional<NoteButton> byKey(final int keyCode) {
        return Optional.ofNullable(keyMap.get(Type.KEYSYM.getOrCreate(keyCode)));
    }

    /**
     * @return The first note that matches the provided {@code matcher}
     */
    public Optional<NoteButton> find(final Predicate<NoteButton> matcher) {
        return stream().filter(matcher).findFirst();
    }

    /**
     * @return The first note that matches the description of the given {@code noteIdentifier}
     */
    public Optional<NoteButton> byIdentifier(final NoteButtonIdentifier noteIdentifier) {
        return find((note) -> noteIdentifier.matches(note.getIdentifier()));
    }
    /**
     * @return The first note playing the given sound, at the given pitch if this instrument
     * {@link #identifiesByPitch() identifies by pitch}
     */
    public Optional<NoteButton> bySound(final NoteSound sound, final int pitch) {
        return find((note) -> sound.equals(note.getSound()) && pitchMatches(note, pitch));
    }
    /**
     * @return The first held note playing the given sound, at the given pitch if this instrument
     * {@link #identifiesByPitch() identifies by pitch}
     */
    public Optional<NoteButton> byHeldSound(final HeldNoteSound sound, final int pitch) {
        return find((note) ->
            (note.getPlayBehavior() instanceof HeldPlayBehavior held)
                && sound.equals(held.getHeldSound())
                && pitchMatches(note, pitch)
        );
    }
    /**
     * Looks the note up by its identifier if present, otherwise by its sound
     */
    public Optional<NoteButton> find(final Optional<NoteButtonIdentifier> noteIdentifier,
                                     final NoteSound sound, final int pitch) {
        return noteIdentifier.isPresent()
            ? byIdentifier(noteIdentifier.get())
            : bySound(sound, pitch);
    }

    /**
     * @return The held sound whose attack is the given sound
     */
    public Optional<HeldNoteSound> toHeldSound(final NoteSound attack) {
        return stream()
            .map(NoteButton::getPlayBehavior)
            .filter((playBehavior) -> playBehavior instanceof HeldPlayBehavior)
            .map((playBehavior) -> ((HeldPlayBehavior) playBehavior).getHeldSound())
            .filter((heldSound) -> heldSound.attack().equals(attack))
            .findFirst();
    }

    /**
     * @return Whether the provided note is of the provided {@code pitch},
     * or always true if this instrument does not {@link #identifiesByPitch() identify by pitch}
     */
    public boolean pitchMatches(final NoteButton note, final int pitch) {
        return !identifyByPitch || (note.getPitch() == pitch);
    }

    /**
     * @return Whether looking notes up by sound also compares their pitch.
     * Used by instruments whose notes share one sound in different pitches.
     */
    public boolean identifiesByPitch() {
        return identifyByPitch;
    }
    public void setIdentifyByPitch(final boolean identifyByPitch) {
        this.identifyByPitch = identifyByPitch;
    }

    //#endregion


    /**
     * Sets the sounds of the tapped notes by their sound slots.
     * Held notes are left as they are.
     */
    public void setSounds(final NoteSound[] sounds) {
        boolean missing = false;

        for (final Entry entry : entries) {
            if (entry.note.getPlayBehavior() instanceof HeldPlayBehavior)
                continue;

            if (entry.soundSlot < sounds.length) {
                entry.note.setSound(sounds[entry.soundSlot]);
            } else {
                missing = true;
            }
        }

        if (missing) {
            GInstrumentMod.LOGGER.warn("Not all sounds were set for an instrument with {} sounds!", sounds.length);
        }
    }
    /**
     * Sets the sounds of the held notes by their sound slots.
     * Tapped notes are left as they are.
     */
    public void setHeldSounds(final HeldNoteSound[] sounds) {
        for (final Entry entry : entries) {
            if (entry.note.getPlayBehavior() instanceof HeldPlayBehavior held) {
                held.setHeldSound(sounds[entry.soundSlot]);
            }
        }
    }
    /**
     * @return The held sounds of the held notes, by their sound slots
     */
    public HeldNoteSound[] getHeldSounds() {
        final HeldNoteSound[] sounds = new HeldNoteSound[
            entries.stream()
                .filter((entry) -> entry.note.getPlayBehavior() instanceof HeldPlayBehavior)
                .mapToInt((entry) -> entry.soundSlot + 1)
                .max().orElse(0)
        ];

        for (final Entry entry : entries) {
            if (entry.note.getPlayBehavior() instanceof HeldPlayBehavior held) {
                sounds[entry.soundSlot] = held.getHeldSound();
            }
        }

        return sounds;
    }


    public void setPitch(final int pitch) {
        forEach((note) -> note.setPitch(pitch));
    }
    public void setLabelSupplier(final NoteLabelSupplier supplier) {
        forEach((note) -> note.setLabelSupplier(supplier));
    }
}
