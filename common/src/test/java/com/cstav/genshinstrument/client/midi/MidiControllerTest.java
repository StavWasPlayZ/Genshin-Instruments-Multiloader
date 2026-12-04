package com.cstav.genshinstrument.client.midi;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sound.midi.MidiDevice;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class MidiControllerTest {

    private static class TestInfo extends MidiDevice.Info {
        TestInfo(final String name) {
            super(name, "test", "test device", "1");
        }
    }

    private final MidiDevice.Info
        first = new TestInfo("first"),
        second = new TestInfo("second");

    @BeforeEach
    void addDevices() {
        MidiController.DEVICES.clear();
        MidiController.DEVICES.put(first, null);
        MidiController.DEVICES.put(second, null);
    }

    @AfterEach
    void clearDevices() {
        MidiController.DEVICES.clear();
    }


    @Test
    void returnsDeviceAtIndex() {
        assertSame(first, MidiController.getInfoFromIndex(0));
        assertSame(second, MidiController.getInfoFromIndex(1));
    }

    @Test
    void returnsNullForMissingDevice() {
        assertNull(MidiController.getInfoFromIndex(-1));
        assertNull(MidiController.getInfoFromIndex(2));
        assertNull(MidiController.getInfoFromIndex(7));
    }
}
