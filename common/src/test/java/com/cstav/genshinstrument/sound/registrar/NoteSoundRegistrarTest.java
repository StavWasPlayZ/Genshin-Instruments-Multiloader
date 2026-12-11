package com.cstav.genshinstrument.sound.registrar;

import com.cstav.genshinstrument.sound.registrar.impl.RegistrarParam;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NoteSoundRegistrarTest {

    /**
     * A registrar that records which sound events it was asked for, instead of registering them
     */
    private static class RecordingRegistrar extends NoteSoundRegistrar {
        final List<Identifier> requested = new ArrayList<>();

        RecordingRegistrar(Identifier baseSoundLocation) {
            super(baseSoundLocation);
        }

        @Override
        protected void setSoundField(Function<SoundEvent, SoundEvent> fieldConsumer, Identifier soundLocation,
                                     Map<RegistrarParam, Object> paramMap) {
            requested.add(soundLocation);
        }
    }


    @Test
    void chainParamsApplyToTheirOwnNoteOnly() {
        final Identifier
            base = Identifier.fromNamespaceAndPath("genshinstrument_test", "chained"),
            first = Identifier.fromNamespaceAndPath("genshinstrument_test", "chained_first"),
            second = Identifier.fromNamespaceAndPath("genshinstrument_test", "chained_second");

        final RecordingRegistrar registrar = new RecordingRegistrar(base);

        registrar.chain(first).stereo().add()
            .chain(second).add();
        registrar.registerNote();

        assertEquals(
            List.of(first, first.withSuffix(NoteSoundRegistrar.STEREO_SUFFIX), second, base),
            registrar.requested
        );
    }

    @Test
    void registrarParamsApplyToRegistrarNotes() {
        final Identifier base = Identifier.fromNamespaceAndPath("genshinstrument_test", "stereo_registrar");
        final RecordingRegistrar registrar = new RecordingRegistrar(base);

        registrar.stereo().registerNote();

        assertEquals(List.of(base, base.withSuffix(NoteSoundRegistrar.STEREO_SUFFIX)), registrar.requested);
    }
}
