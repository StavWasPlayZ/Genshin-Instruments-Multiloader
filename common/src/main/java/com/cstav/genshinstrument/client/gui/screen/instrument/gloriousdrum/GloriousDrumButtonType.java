package com.cstav.genshinstrument.client.gui.screen.instrument.gloriousdrum;

import com.cstav.genshinstrument.sound.GISounds;
import com.cstav.genshinstrument.sound.NoteSound;
import com.cstav.genshinstrument.util.LabelUtil;

// Also used by the server as an identifier for the drum, so it lives in the main
// source set despite its package
public enum GloriousDrumButtonType {
    DON(GISounds.GLORIOUS_DRUM[0], "glorious_drum.don"),
    KA(GISounds.GLORIOUS_DRUM[1], "glorious_drum.ka");

    private final String transKey;
    private final NoteSound sound;

    private GloriousDrumButtonType(NoteSound sound, String transKey) {
        this.sound = sound;
        this.transKey = LabelUtil.TRANSLATABLE_PATH + transKey;
    }

    public NoteSound getSound() {
        return sound;
    }
    public String getTransKey() {
        return transKey;
    }
}