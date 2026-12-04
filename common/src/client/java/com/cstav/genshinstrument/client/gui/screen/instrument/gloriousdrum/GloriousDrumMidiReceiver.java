package com.cstav.genshinstrument.client.gui.screen.instrument.gloriousdrum;

import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import com.cstav.genshinstrument.client.midi.InstrumentMidiReceiver;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jetbrains.annotations.Nullable;

/**
 * Plays dons and kas by MIDI note, alternating between the left and right drums.
 * Which notes play which drum depends on the {@link ModClientConfigs#DOMINANT_DRUM_TYPE dominant drum type}.
 */
@Environment(EnvType.CLIENT)
public class GloriousDrumMidiReceiver extends InstrumentMidiReceiver {
    private static boolean donRight = false, kaRight = false;

    public GloriousDrumMidiReceiver(final AratakisGreatAndGloriousDrumScreen instrument) {
        super(instrument);
    }


    @Override
    protected @Nullable NoteButton handleMidiPress(int note, int key) {
        final GloriousDrumButtonType drumType = gloriousDrumTypeOf(note);
        instrument.transposition().setPitch(
            note - (drumType == GloriousDrumButtonType.KA ? 19 : 2)
        );

        return nextDrum(drumType);
    }

    private static GloriousDrumButtonType gloriousDrumTypeOf(int note) {
        final boolean isKa = (ddt() == DominantGloriousDrumType.KA)
                || ((ddt() == DominantGloriousDrumType.BOTH) && (note >= 12));

        return isKa ? GloriousDrumButtonType.KA : GloriousDrumButtonType.DON;
    }

    private @Nullable NoteButton nextDrum(final GloriousDrumButtonType type) {
        final boolean right = (type == GloriousDrumButtonType.KA) ? kaRight : donRight;

        for (final NoteButton noteButton : instrument.notes()) {
            final GloriousDrumNoteButton drum = (GloriousDrumNoteButton) noteButton;
            if ((drum.btnType != type) || (drum.isRight != right))
                continue;

            if (type == GloriousDrumButtonType.KA) {
                kaRight = !right;
            } else {
                donRight = !right;
            }
            return drum;
        }

        return null;
    }

    @Override
    protected NoteButton getLowestNote() {
        return instrument.notes().stream()
            .map((btn) -> ((GloriousDrumNoteButton)btn))
            .filter((btn) -> btn.btnType == getDrumTypeOf(GloriousDrumButtonType.DON))
            .findFirst().orElseThrow();
    }
    @Override
    protected NoteButton getHighestNote() {
        return instrument.notes().stream()
            .map((btn) -> ((GloriousDrumNoteButton)btn))
            .filter((btn) -> btn.btnType == getDrumTypeOf(GloriousDrumButtonType.KA))
            .findFirst().orElseThrow();
    }

    /**
     * @param btnType The preferred button type
     * @return The preferred button type if {@code ddt} is {@link DominantGloriousDrumType#BOTH both},
     * or the other when forced to.
     */
    private static GloriousDrumButtonType getDrumTypeOf(GloriousDrumButtonType btnType) {
        DominantGloriousDrumType ddt = ddt();

        return (ddt == DominantGloriousDrumType.BOTH)
            ? btnType
            : ((ddt == DominantGloriousDrumType.DON)
            ? GloriousDrumButtonType.DON
            : GloriousDrumButtonType.KA
        )
            ;
    }


    @Override
    protected int minMidiNote() {
        return ((ddt() == DominantGloriousDrumType.BOTH) || ddt() == DominantGloriousDrumType.DON) ? -10 : 7;
    }
    @Override
    protected int maxMidiNote() {
        return ((ddt() == DominantGloriousDrumType.BOTH) || ddt() == DominantGloriousDrumType.KA) ? 32 : 15;
    }

    private static DominantGloriousDrumType ddt() {
        return ModClientConfigs.DOMINANT_DRUM_TYPE.get();
    }
}
