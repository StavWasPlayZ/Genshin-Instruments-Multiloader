package com.cstav.genshinstrument.util;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CommonUtilTest {

    @Test
    void pyWrapCountsNegativesBackwards() {
        assertEquals(3, CommonUtil.pyWrap(3, 7));
        assertEquals(6, CommonUtil.pyWrap(-1, 7));
        assertEquals(0, CommonUtil.pyWrap(-7, 7));
        assertEquals(6, CommonUtil.pyWrap(-15, 7));
    }

    @Test
    void wrapAroundWrapsPastTheEnd() {
        assertEquals(0, CommonUtil.wrapAround(0, 7));
        assertEquals(6, CommonUtil.wrapAround(6, 7));
        assertEquals(0, CommonUtil.wrapAround(7, 7));
        assertEquals(2, CommonUtil.wrapAround(16, 7));
    }

    @Test
    void doublyPyWrapWrapsBothWays() {
        for (int i = -30; i <= 30; i++) {
            assertEquals(Math.floorMod(i, 7), CommonUtil.doublyPyWrap(i, 7), String.valueOf(i));
        }
    }


    @Test
    void roundsHalfUp() {
        assertEquals(1.01, CommonUtil.round(1.005, 2));
        assertEquals(3, CommonUtil.round(2.5, 0));
        assertEquals(-3, CommonUtil.round(-2.5, 0));
        assertEquals(.3, CommonUtil.round(.1 + .2, 5));
    }

    @Test
    void resourceFromAppendsToThePath() {
        assertEquals(
            ResourceLocation.fromNamespaceAndPath("genshinstrument", "textures/gui/note"),
            CommonUtil.getResourceFrom(ResourceLocation.fromNamespaceAndPath("genshinstrument", "textures/gui"), "note")
        );
    }

    @Test
    void findsExpectedConstructors() throws ReflectiveOperationException {
        assertEquals("a", CommonUtil.getExpectedConstructor(String.class, String.class).newInstance("a"));

        final RuntimeException missing = assertThrows(RuntimeException.class,
            () -> CommonUtil.getExpectedConstructor(String.class, Thread.class));
        assertInstanceOf(NoSuchMethodException.class, missing.getCause());
    }
}
