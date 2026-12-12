package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.Logger;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The colour logic of {@code instrument_style.json}: fallbacks, the removed legacy format and malformed styles.
 * A broken style is the pack's problem; GI only has to warn and keep going.
 */
class InstrumentThemeLoaderTest {
    private static final Color
        RED = new Color(255, 0, 0), GREEN = new Color(0, 255, 0), BLUE = new Color(0, 0, 255),
        DEFAULT_PRESSED = new Color(255, 249, 239);

    private static final ResourceLocation ROOT =
        ResourceLocation.fromNamespaceAndPath("genshinstrument", "test/instrument");

    private final List<LogEvent> logs = new ArrayList<>();
    private AbstractAppender appender;
    private Logger loaderLogger;

    @BeforeEach
    void captureLogs() {
        loaderLogger = ((LoggerContext) LogManager.getContext(false)).getLogger(InstrumentThemeLoader.class.getName());
        appender = new AbstractAppender("InstrumentThemeLoaderTest", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(final LogEvent event) {
                logs.add(event.toImmutable());
            }
        };
        appender.start();
        loaderLogger.addAppender(appender);
    }

    @AfterEach
    void stopCapturing() {
        loaderLogger.removeAppender(appender);
        appender.stop();
    }


    private static InstrumentThemeLoader loader() {
        final ResourceLocation id = ResourceLocation.fromNamespaceAndPath("genshinstrument", "test_instrument");
        return new InstrumentThemeLoader(ROOT, id);
    }

    private static InstrumentThemeLoader loaded(final String styleJson) {
        final InstrumentThemeLoader loader = loader();
        loader.loadColorTheme(JsonParser.parseString(styleJson).getAsJsonObject());
        return loader;
    }

    private boolean logged(final Level level, final String messagePart) {
        return logs.stream().anyMatch((event) ->
            event.getLevel() == level && event.getMessage().getFormattedMessage().contains(messagePart)
        );
    }


    @Test
    void readsEveryColour() {
        final InstrumentThemeLoader loader = loaded("""
            {
                "note": {"released": [255, 0, 0], "pressed": [0, 255, 0]},
                "label": {"released": [0, 0, 255], "pressed": [255, 0, 0]},
                "note_ring": [0, 255, 0]
            }""");

        assertEquals(RED, loader.getRawNoteReleased());
        assertEquals(GREEN, loader.getRawNotePressed());
        assertEquals(BLUE, loader.getRawLabelReleased());
        assertEquals(RED, loader.getRawLabelPressed());
        assertEquals(GREEN, loader.getRawNoteRing());
    }

    @Test
    void noteRingFallsBackToTheReleasedLabel() {
        final InstrumentThemeLoader loader = loaded("""
            {"note": {"released": [255, 0, 0]}, "label": {"released": [0, 255, 0]}}""");

        assertEquals(GREEN, loader.getRawNoteRing());
    }

    @Test
    void pressedColoursFallBackToTheDefaults() {
        final InstrumentThemeLoader loader = loaded("""
            {"note": {"released": [255, 0, 0]}, "label": {"released": [0, 255, 0]}}""");

        assertEquals(DEFAULT_PRESSED, loader.getRawNotePressed());
        // The pressed label follows the pressed note
        assertEquals(DEFAULT_PRESSED, loader.getRawLabelPressed());
    }

    @Test
    void missingPropertiesFallBackToTheDefaults() {
        final InstrumentThemeLoader loader = loaded("{}");

        assertEquals(Color.BLACK, loader.getRawNoteReleased());
        assertEquals(DEFAULT_PRESSED, loader.getRawNotePressed());
        assertEquals(Color.BLACK, loader.getRawLabelReleased());
        assertEquals(DEFAULT_PRESSED, loader.getRawLabelPressed());
        assertEquals(Color.BLACK, loader.getRawNoteRing());
    }

    @Test
    void legacyKeysAreIgnoredWithAWarning() {
        final InstrumentThemeLoader loader = loaded("""
            {
                "note_theme": [255, 0, 0],
                "label_theme": [0, 0, 255],
                "note_pressed_theme": [0, 255, 0],
                "note_ring_theme": [255, 0, 255]
            }""");

        assertEquals(Color.BLACK, loader.getRawNoteReleased());
        assertEquals(DEFAULT_PRESSED, loader.getRawNotePressed());
        assertEquals(Color.BLACK, loader.getRawLabelReleased());
        assertEquals(Color.BLACK, loader.getRawNoteRing());
        assertTrue(logged(Level.WARN, "removed legacy styler format"));
    }

    @Test
    void malformedColoursFallBackToTheDefaults() {
        final InstrumentThemeLoader loader = assertDoesNotThrow(() -> loaded("""
            {
                "note": {"released": [255, "red", 0], "pressed": "yellow"},
                "label": {"released": [0, 0]},
                "note_ring": [255, 0, 0]
            }"""));

        assertEquals(Color.BLACK, loader.getRawNoteReleased());
        assertEquals(DEFAULT_PRESSED, loader.getRawNotePressed());
        assertEquals(Color.BLACK, loader.getRawLabelReleased());
        // The valid property still applies
        assertEquals(RED, loader.getRawNoteRing());
    }

    @Test
    void malformedStyleFileIsSkippedWithoutThrowing() {
        final InstrumentThemeLoader loader = loader();

        final String cutOff = "{\n    \"note\": {\n        \"released\": [255, 0, 0]\n";

        assertDoesNotThrow(() -> loader.performReload(resources(cutOff)));
        assertEquals(Color.BLACK, loader.getRawNoteReleased());
        assertEquals(Color.BLACK, loader.getRawNoteRing());
    }

    @Test
    void wronglyShapedStyleIsSkippedWithoutThrowing() {
        final InstrumentThemeLoader loader = loader();

        assertDoesNotThrow(() -> loader.performReload(resources("""
            {"note": [255, 0, 0], "label": {"released": [0, 255, 0]}}""")));
        assertEquals(Color.BLACK, loader.getRawLabelReleased());
    }


    /**
     * @return A resource manager that holds only the test instrument's style, with the given content
     */
    private static ResourceManager resources(final String styleJson) {
        final ResourceLocation styleLocation = ROOT.withSuffix("/" + InstrumentThemeLoader.JSON_STYLER_NAME);
        final Resource style = new Resource(null, () ->
            new ByteArrayInputStream(styleJson.getBytes(StandardCharsets.UTF_8))
        );

        return new ResourceManager() {
            @Override
            public @NotNull Optional<Resource> getResource(final @NotNull ResourceLocation location) {
                return location.equals(styleLocation) ? Optional.of(style) : Optional.empty();
            }

            @Override
            public @NotNull Set<String> getNamespaces() {
                return Set.of(styleLocation.getNamespace());
            }
            @Override
            public @NotNull List<Resource> getResourceStack(final @NotNull ResourceLocation location) {
                return getResource(location).stream().toList();
            }
            @Override
            public @NotNull Map<ResourceLocation, Resource> listResources(
                final @NotNull String path, final @NotNull Predicate<ResourceLocation> filter) {
                return Map.of();
            }
            @Override
            public @NotNull Map<ResourceLocation, List<Resource>> listResourceStacks(
                final @NotNull String path, final @NotNull Predicate<ResourceLocation> filter) {
                return Map.of();
            }
            @Override
            public @NotNull Stream<PackResources> listPacks() {
                return Stream.empty();
            }
        };
    }
}
