package com.cstav.genshinstrument.event;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import javax.sound.midi.MidiMessage;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
@FunctionalInterface
public interface MidiEvent {

    Event<MidiEvent> EVENT = EventFactory.createLoop();

    void onMidi(MidiEventArgs args);

    record MidiEventArgs(MidiMessage message, long timeStamp) { }

}
