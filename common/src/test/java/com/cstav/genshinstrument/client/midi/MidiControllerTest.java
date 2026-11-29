package com.cstav.genshinstrument.client.midi;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.sound.midi.MidiDevice;
import javax.sound.midi.MidiSystem;
import javax.sound.midi.MidiUnavailableException;
import javax.sound.midi.Receiver;
import javax.sound.midi.Transmitter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MidiControllerTest {

    private static class TestInfo extends MidiDevice.Info {
        TestInfo(final String name) {
            super(name, "test", "test device", "1");
        }
    }

    /**
     * A MIDI input port that counts how often it was opened and closed
     */
    private static class TestDevice implements MidiDevice {
        private final Info info;
        private boolean open;
        private int opens, closes;
        private boolean failOpen;

        TestDevice(final Info info) {
            this.info = info;
        }

        @Override
        public Info getDeviceInfo() {
            return info;
        }

        @Override
        public void open() throws MidiUnavailableException {
            if (failOpen)
                throw new MidiUnavailableException("busy");

            open = true;
            opens++;
        }

        @Override
        public void close() {
            if (open) {
                closes++;
            }
            open = false;
        }

        @Override
        public boolean isOpen() {
            return open;
        }

        @Override
        public long getMicrosecondPosition() {
            return -1;
        }

        @Override
        public int getMaxReceivers() {
            return 0;
        }

        @Override
        public int getMaxTransmitters() {
            return -1;
        }

        @Override
        public Receiver getReceiver() throws MidiUnavailableException {
            throw new MidiUnavailableException();
        }

        @Override
        public List<Receiver> getReceivers() {
            return List.of();
        }

        @Override
        public Transmitter getTransmitter() {
            return new Transmitter() {
                private Receiver receiver;

                @Override
                public void setReceiver(final Receiver receiver) {
                    this.receiver = receiver;
                }

                @Override
                public Receiver getReceiver() {
                    return receiver;
                }

                @Override
                public void close() {
                }
            };
        }

        @Override
        public List<Transmitter> getTransmitters() {
            return List.of();
        }
    }

    private final MidiDevice.Info
        first = new TestInfo("first"),
        second = new TestInfo("second");

    private final TestDevice
        firstDevice = new TestDevice(first),
        secondDevice = new TestDevice(second);

    @BeforeEach
    void addDevices() {
        MidiController.DEVICES.clear();
        MidiController.DEVICES.put(first, firstDevice);
        MidiController.DEVICES.put(second, secondDevice);
    }

    @AfterEach
    void clearDevices() {
        MidiController.unloadDevice();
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


    @Test
    void findsDeviceById() {
        assertSame(second, MidiController.findDevice(MidiController.getDeviceId(second)));
        assertNull(MidiController.findDevice(""));
        assertNull(MidiController.findDevice(MidiController.getDeviceId(new TestInfo("unplugged"))));
    }

    @Test
    void findsDeviceByIdAfterReorder() {
        MidiController.DEVICES.clear();
        MidiController.DEVICES.put(second, secondDevice);
        MidiController.DEVICES.put(first, firstDevice);

        assertSame(first, MidiController.findDevice(MidiController.getDeviceId(first)));
    }

    @Test
    void filtersJavaBuiltIns() throws MidiUnavailableException {
        assertTrue(MidiController.isJavaBuiltIn(MidiSystem.getSequencer(false)));
        assertTrue(MidiController.isJavaBuiltIn(MidiSystem.getSynthesizer()));
        assertFalse(MidiController.isJavaBuiltIn(firstDevice));
    }


    @Test
    void switchingClosesPreviousDevice() {
        MidiController.loadDevice(first);
        MidiController.openForListen();
        MidiController.loadDevice(second);
        MidiController.openForListen();

        assertFalse(firstDevice.isOpen());
        assertTrue(secondDevice.isOpen());
        assertSame(secondDevice, MidiController.getCurrDevice());
        assertTrue(MidiController.isTransmitting());
    }

    @Test
    void unloadingForgetsDevice() {
        MidiController.loadDevice(first);
        MidiController.openForListen();
        MidiController.unloadDevice();

        assertFalse(firstDevice.isOpen());
        assertNull(MidiController.getCurrDevice());
        assertNull(MidiController.getDeviceTransmitter());
        assertFalse(MidiController.isTransmitting());
        assertFalse(MidiController.isLoaded(0));
    }

    @Test
    void reopensDeviceAfterUnload() {
        MidiController.loadDevice(first);
        MidiController.openForListen();
        MidiController.unloadDevice();

        MidiController.loadDevice(first);
        MidiController.openForListen();

        assertTrue(firstDevice.isOpen());
        assertEquals(2, firstDevice.opens);
        assertEquals(1, firstDevice.closes);
        assertTrue(MidiController.isTransmitting());
    }

    @Test
    void failedOpenLeavesNothingLoaded() {
        firstDevice.failOpen = true;

        MidiController.loadDevice(first);
        MidiController.openForListen();

        assertFalse(MidiController.isTransmitting());
        assertNull(MidiController.getCurrDevice());
        assertFalse(MidiController.isLoaded(0));
    }
}
