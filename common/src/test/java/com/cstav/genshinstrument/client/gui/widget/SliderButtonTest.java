package com.cstav.genshinstrument.client.gui.widget;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SliderButtonTest {

    private static SliderButton slider(final double value, final double min, final double max) {
        return new SliderButton(100, value, min, max) {
            @Override
            public @NotNull Component getMessage() {
                return Component.empty();
            }

            @Override
            protected void applyValue() {
            }
        };
    }

    @Test
    void returnsTheInitialValueAcrossTheRange() {
        // Pitch: -12 to 12, as in the options screen
        for (int pitch = -12; pitch <= 12; pitch++) {
            assertEquals(pitch, slider(pitch, -12, 12).getValueClamped(), 1e-9, String.valueOf(pitch));
        }
        // MIDI octave shift and channel
        assertEquals(0, slider(0, -5, 5).getValueClamped(), 1e-9);
        assertEquals(7, slider(7, 0, 15).getValueClamped(), 1e-9);
        // Volume
        assertEquals(.5, slider(.5, 0, 1).getValueClamped(), 1e-9);
    }

    @Test
    void clampsOutOfRangeValues() {
        assertEquals(-12, slider(-20, -12, 12).getValueClamped(), 1e-9);
        assertEquals(12, slider(20, -12, 12).getValueClamped(), 1e-9);
    }

}
