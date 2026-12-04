package com.cstav.genshinstrument.client.midi;

import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.event.MidiEvent;
import com.mojang.logging.LogUtils;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import javax.sound.midi.*;
import javax.sound.midi.MidiDevice.Info;
import java.util.Iterator;
import java.util.LinkedHashMap;

/**
 * Holds the MIDI device the client listens to.
 * All of its methods are meant to be called from the render thread.
 */
@Environment(EnvType.CLIENT)
public final class MidiController {
    private MidiController() {}

    public static final Logger LOGGER = LogUtils.getLogger();

    public static final LinkedHashMap<MidiDevice.Info, MidiDevice> DEVICES = new LinkedHashMap<>();

    private static @Nullable MidiDevice currDevice;
    private static @Nullable Transmitter deviceTransmitter;
    private static @Nullable Info info;
    private static boolean isTransmitting = false;

    public static void reloadDevices() {
        LOGGER.info("Reloading MIDI devices...");
        DEVICES.clear();

        final MidiDevice.Info[] infos = MidiSystem.getMidiDeviceInfo();

        for (final Info info : infos) {
            final MidiDevice device;

            try {
                device = MidiSystem.getMidiDevice(info);
            } catch (Exception e) {
                LOGGER.error("Unexpected error occurred while trying to obtain MIDI device {}", info.getName().strip(), e);
                continue;
            }

            if (device.getMaxTransmitters() == 0) {
                LOGGER.debug("MIDI device {} cannot transmit MIDI; omitting!", info.getName().strip());
                continue;
            }
            if (isJavaBuiltIn(device)) {
                LOGGER.debug("MIDI device {} is a Java builtin; omitting!", info.getName().strip());
                continue;
            }

            LOGGER.debug("Found transmittable MIDI device {}", info.getName().strip());
            DEVICES.put(info, device);
        }
    }

    /**
     * @return Whether the provided device is one of Java's own software devices
     * (its sequencer or synthesizer) rather than an actual MIDI port
     */
    static boolean isJavaBuiltIn(final MidiDevice device) {
        return (device instanceof Sequencer) || (device instanceof Synthesizer);
    }

    /**
     * Reloads the list of MIDI devices only if there are none
     * @return Whether there are still no devices available
     * @see MidiController#reloadDevices
     */
    public static boolean reloadIfEmpty() {
        if (DEVICES.isEmpty()) {
            reloadDevices();
        }

        return DEVICES.isEmpty();
    }


    public static void loadDevice(final int infoIndex) {
        if (reloadIfEmpty()) {
            LOGGER.warn("Attempted to load MIDI device #{}, but there are no devices available!", infoIndex);
            return;
        }

        loadDevice(getInfoFromIndex(infoIndex));
    }
    /**
     * Unloads the current device and selects the provided one.
     * Call {@link MidiController#openForListen} to start listening to it.
     * @param newInfo The device to load, or null to only unload the current one
     */
    public static void loadDevice(final @Nullable Info newInfo) {
        unloadDevice();

        if (newInfo == null)
            return;

        info = newInfo;
        currDevice = DEVICES.get(newInfo);
    }
    public static void unloadDevice() {
        if (deviceTransmitter != null) {
            deviceTransmitter.close();
            deviceTransmitter = null;
        }
        if (currDevice != null) {
            currDevice.close();
            currDevice = null;
        }

        info = null;
        isTransmitting = false;
    }

    public static void loadByConfigs() {
        if (!ModClientConfigs.MIDI_ENABLED.get()) {
            unloadDevice();
            return;
        }

        // The device may have been plugged in or out since the list was last read
        reloadDevices();

        final Info configuredInfo = getConfiguredDevice();
        if (configuredInfo == null) {
            if (!ModClientConfigs.MIDI_DEVICE.get().isEmpty()) {
                LOGGER.warn("MIDI device {} is not available", ModClientConfigs.MIDI_DEVICE.get());
            }

            unloadDevice();
            return;
        }

        // Reopen it even if it is already open: a device that was unplugged and plugged back in
        // may keep its Info, while the connection we opened before is dead
        loadDevice(configuredInfo);
        openForListen();
    }

    /**
     * @return The device saved in the configs, or null if none is saved, or it's not
     * in {@link MidiController#DEVICES} - e.g. it was disconnected since
     */
    public static @Nullable Info getConfiguredDevice() {
        migrateLegacyDeviceIndex();
        return findDevice(ModClientConfigs.MIDI_DEVICE.get());
    }

    /**
     * @param deviceId A device ID as given by {@link MidiController#getDeviceId}
     * @return The matching device in {@link MidiController#DEVICES}, or null if there is none
     */
    static @Nullable Info findDevice(final String deviceId) {
        if (deviceId.isEmpty())
            return null;

        for (final Info info : DEVICES.keySet()) {
            if (getDeviceId(info).equals(deviceId))
                return info;
        }

        return null;
    }

    /**
     * @return The value saved in the configs to identify this device
     */
    public static String getDeviceId(final Info info) {
        return infoAsString(info);
    }

    /**
     * Older versions saved the device as an index into the device list,
     * which shifts whenever devices are added, removed or filtered.
     * Converts such an index into a device ID.
     */
    private static void migrateLegacyDeviceIndex() {
        final int oldIdx = ModClientConfigs.MIDI_DEVICE_INDEX.get();
        if (oldIdx == -1)
            return;

        ModClientConfigs.MIDI_DEVICE_INDEX.set(-1);
        if (!ModClientConfigs.MIDI_DEVICE.get().isEmpty())
            return;

        final Info legacyInfo = getLegacyInfo(oldIdx);
        if (legacyInfo == null) {
            LOGGER.warn("Legacy MIDI device #{} is not available; setting device to none", oldIdx);
            return;
        }

        ModClientConfigs.MIDI_DEVICE.set(getDeviceId(legacyInfo));
        LOGGER.info("Migrated legacy MIDI device #{} to {}", oldIdx, getDeviceId(legacyInfo));
    }

    /**
     * @return The device at the provided index of the device list as older versions built it
     * (Java's built-in devices included), or null if there is none, or it is a built-in one
     */
    private static @Nullable Info getLegacyInfo(final int legacyIndex) {
        int i = 0;

        for (final Info info : MidiSystem.getMidiDeviceInfo()) {
            final MidiDevice device;

            try {
                device = MidiSystem.getMidiDevice(info);
            } catch (Exception e) {
                continue;
            }

            if (device.getMaxTransmitters() == 0)
                continue;

            if (i++ == legacyIndex)
                return isJavaBuiltIn(device) ? null : info;
        }

        return null;
    }


    public static @Nullable MidiDevice getCurrDevice() {
        return currDevice;
    }
    public static @Nullable Transmitter getDeviceTransmitter() {
        return deviceTransmitter;
    }

    public static boolean isLoaded(final int infoIndex) {
        return (info != null) && info.equals(getInfoFromIndex(infoIndex));
    }


    public static void openForListen() {
        final MidiDevice device = currDevice;
        if (isTransmitting || (device == null))
            return;

        try {
            device.open();
            deviceTransmitter = device.getTransmitter();

            deviceTransmitter.setReceiver(new Receiver() {

                @Override
                public void send(MidiMessage message, long timeStamp) {
                    // We only want this to run on the render thread, not the MIDI one
                    Minecraft.getInstance().execute(() -> {
                        try {
                            MidiEvent.EVENT.invoker().onMidi(new MidiEvent.MidiEventArgs(message, timeStamp));
                        } catch (Exception e) {
                            LOGGER.error("Error occurred while handling a MIDI message", e);
                        }
                    });
                }

                @Override
                public void close() {
                    // dunno
                }

            });

            isTransmitting = true;
        } catch (Exception e) {
            LOGGER.error("Error occurred while opening MIDI device for listen!" +
                    "\nDevice: {}", infoAsString(device.getDeviceInfo()), e);
            unloadDevice();
        }

    }

    public static boolean isTransmitting() {
        return isTransmitting;
    }



    public static int getInfoSerial(final Info info) {
        int i = 0;

        for (final Info _info : DEVICES.keySet()) {
            if (info.equals(_info))
                return i;

            i++;
        }

        LOGGER.error("Failed to retrieve info from devices map!: {}", infoAsString(info), new RuntimeException());
        return -1;
    }

    /**
     * @return The device info at the provided index, or null if there is none -
     * e.g. the device was disconnected since the index was saved
     */
    public static @Nullable Info getInfoFromIndex(final int index) {
        if ((index < 0) || (index >= DEVICES.size()))
            return null;

        final Iterator<Info> infoIterator = DEVICES.keySet().iterator();

        for (int i = 0; i < index; i++) {
            infoIterator.next();
        }

        return infoIterator.next();
    }

    public static String infoAsString(final Info info) {
        return info.getName().strip() +" - "+ info.getDescription() + " ("+info.getVendor()+")";
    }

}
