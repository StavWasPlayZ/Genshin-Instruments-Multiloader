package com.cstav.genshinstrument.sound.registrar;

import com.cstav.genshinstrument.sound.registrar.impl.RegistrarParam;
import net.minecraft.resources.ResourceLocation;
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
        final List<ResourceLocation> requested = new ArrayList<>();

        RecordingRegistrar(ResourceLocation baseSoundLocation) {
            super(baseSoundLocation);
        }

        @Override
        protected void setSoundField(Function<SoundEvent, SoundEvent> fieldConsumer, ResourceLocation soundLocation,
                                     Map<RegistrarParam, Object> paramMap) {
            requested.add(soundLocation);
        }
    }


    @Test
    void chainParamsApplyToTheirOwnNoteOnly() {
        final ResourceLocation
            base = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "chained"),
            first = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "chained_first"),
            second = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "chained_second");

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
        final ResourceLocation base = ResourceLocation.fromNamespaceAndPath("genshinstrument_test", "stereo_registrar");
        final RecordingRegistrar registrar = new RecordingRegistrar(base);

        registrar.stereo().registerNote();

        assertEquals(List.of(base, base.withSuffix(NoteSoundRegistrar.STEREO_SUFFIX)), registrar.requested);
    }
}
