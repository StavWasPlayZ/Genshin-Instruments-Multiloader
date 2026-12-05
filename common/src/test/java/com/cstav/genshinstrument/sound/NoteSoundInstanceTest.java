package com.cstav.genshinstrument.sound;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.networking.packet.instrument.util.InstrumentPacketUtil;
import net.minecraft.SharedConstants;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.valueproviders.ConstantFloat;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NoteSoundInstanceTest {

    // Float providers need the registries
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Sound sound(final int attenuationDistance) {
        return new Sound(
            GInstrumentMod.loc("windsong_lyre/note_0"),
            ConstantFloat.of(.5f), ConstantFloat.of(2), 3,
            Sound.Type.FILE, true, true,
            attenuationDistance
        );
    }

    @Test
    void defaultRangeIsExtendedToPlayDistance() {
        final Sound original = sound(16);
        final Sound extended = NoteSoundInstance.withPlayRange(original);

        assertEquals(InstrumentPacketUtil.PLAY_DISTANCE, extended.getAttenuationDistance());

        // Everything else is kept
        assertEquals(original.getLocation(), extended.getLocation());
        assertSame(original.getVolume(), extended.getVolume());
        assertSame(original.getPitch(), extended.getPitch());
        assertEquals(original.getWeight(), extended.getWeight());
        assertEquals(original.getType(), extended.getType());
        assertEquals(original.shouldStream(), extended.shouldStream());
        assertEquals(original.shouldPreload(), extended.shouldPreload());
    }

    @Test
    void longerRangeIsKept() {
        final Sound original = sound(InstrumentPacketUtil.PLAY_DISTANCE + 8);
        assertSame(original, NoteSoundInstance.withPlayRange(original));
    }

    @Test
    void emptySoundsKeepTheirIdentity() {
        assertSame(SoundManager.EMPTY_SOUND, NoteSoundInstance.withPlayRange(SoundManager.EMPTY_SOUND));
        assertSame(SoundManager.INTENTIONALLY_EMPTY_SOUND,
            NoteSoundInstance.withPlayRange(SoundManager.INTENTIONALLY_EMPTY_SOUND));
    }

}
