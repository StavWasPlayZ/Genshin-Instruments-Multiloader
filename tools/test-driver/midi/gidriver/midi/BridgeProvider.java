package gidriver.midi;

import javax.sound.midi.*;
import javax.sound.midi.spi.MidiDeviceProvider;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.*;

/** Test-only: bridges `aseqdump -p 14:0` (ALSA seq Midi Through) into Java Sound. */
public class BridgeProvider extends MidiDeviceProvider {
    static final MidiDevice.Info INFO = new MidiDevice.Info("GI Test Midi Through", "gidriver", "aseqdump bridge", "1.0") {};
    static final BridgeDevice DEVICE = new BridgeDevice();

    @Override public MidiDevice.Info[] getDeviceInfo() { return new MidiDevice.Info[]{INFO}; }
    @Override public MidiDevice getDevice(MidiDevice.Info info) {
        if (info.equals(INFO)) return DEVICE;
        throw new IllegalArgumentException();
    }

    static class BridgeDevice implements MidiDevice {
        private Process proc;
        private final List<Transmitter> transmitters = new CopyOnWriteArrayList<>();
        private static final Pattern NOTE = Pattern.compile("Note (on|off)\\s+(\\d+), note (\\d+), velocity (\\d+)");

        @Override public Info getDeviceInfo() { return INFO; }
        @Override public synchronized void open() throws MidiUnavailableException {
            if (proc != null) return;
            try {
                proc = new ProcessBuilder("aseqdump", "-p", System.getProperty("gidriver.midiport", "14:0")).redirectErrorStream(true).start();
            } catch (Exception e) { throw new MidiUnavailableException(e.toString()); }
            final Process p = proc;
            final Thread t = new Thread(() -> {
                try (BufferedReader br = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
                    String l;
                    while ((l = br.readLine()) != null) {
                        final Matcher m = NOTE.matcher(l);
                        if (!m.find()) continue;
                        final ShortMessage sm = new ShortMessage(m.group(1).equals("on") ? ShortMessage.NOTE_ON : ShortMessage.NOTE_OFF,
                            Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3)), Integer.parseInt(m.group(4)));
                        for (Transmitter tr : transmitters) {
                            final Receiver r = tr.getReceiver();
                            if (r != null) r.send(sm, -1);
                        }
                    }
                } catch (Exception ignored) {}
            }, "gi-midi-bridge");
            t.setDaemon(true);
            t.start();
        }
        @Override public synchronized void close() {
            if (proc != null) { proc.destroy(); proc = null; }
        }
        @Override public synchronized boolean isOpen() { return proc != null; }
        @Override public long getMicrosecondPosition() { return -1; }
        @Override public int getMaxReceivers() { return 0; }
        @Override public int getMaxTransmitters() { return -1; }
        @Override public Receiver getReceiver() throws MidiUnavailableException { throw new MidiUnavailableException(); }
        @Override public List<Receiver> getReceivers() { return List.of(); }
        @Override public Transmitter getTransmitter() {
            final Transmitter t = new Transmitter() {
                private Receiver r;
                @Override public void setReceiver(Receiver receiver) { r = receiver; }
                @Override public Receiver getReceiver() { return r; }
                @Override public void close() { transmitters.remove(this); }
            };
            transmitters.add(t);
            return t;
        }
        @Override public List<Transmitter> getTransmitters() { return new ArrayList<>(transmitters); }
    }
}
