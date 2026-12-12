package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import java.awt.Color;
import java.io.BufferedReader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.note.NoteButton;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.VisibleForTesting;
import org.slf4j.Logger;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;

import dev.architectury.registry.ReloadListenerRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;

/**
 * <p>
 * Responsible for loading and processing the instrument style JSON object, used as {@code instrument_style.json}.
 * See {@link InstrumentThemeLoader#loadColorTheme(JsonObject) implementations} to learn more about built-in properties.
 * </p>
 * 
 * This class must be initialized during mod setup.
 */
@Environment(EnvType.CLIENT)
public class InstrumentThemeLoader {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final String JSON_STYLER_NAME = "instrument_style.json";

    public static final ResourceLocation
        INSTRUMENTS_META_LOC = InstrumentResources.getInternalResourceFromGlob("instruments.meta.json"),
        GLOBAL_LOC = InstrumentResources.getInternalResourceFromGlob("instrument/global")
    ;

    /**
     * Subscribes this loader to client resource reloads.
     * <p>
     * Must be called during client initialization, and deliberately <i>not</i> from a
     * static initializer: Forge only accepts reload listeners inside a single event
     * fired from Minecraft's constructor, so registering off the back of whenever this
     * class happens to be loaded is a silent no-op if that moment has passed.
     */
    public static void load() {
        subscribeResourcesReloadEvent();
    }

    private static boolean isGlobalThemed;
    public static boolean isGlobalThemed() {
        return isGlobalThemed;
    }
        

    private static final HashMap<ResourceLocation, JsonObject> CACHES = new HashMap<>();


    private static final ArrayList<InstrumentThemeLoader> LOADERS = new ArrayList<>();
    private static final HashMap<ResourceLocation, InstrumentThemeLoader> BY_INSTRUMENT = new HashMap<>();
    private static boolean resourcesLoaded = false;
    private static final Color DEF_PRESSED_THEME = new Color(255, 249, 239);

    public final ResourceLocation resourcesRootDir;
    /**
     * The ID of the instrument using the resources.
     * Used for logging purposes.
     */
    public final ResourceLocation instrumentId;
    /**
     * The ID of the used instrument's resources
     */
    public final ResourceLocation subjectInstrumentId;
    private final boolean ignoreGlobal;

    private Color
        rawLabelPressed = Color.BLACK, rawLabelReleased = Color.BLACK,
        rawNotePressed = Color.BLACK, rawNoteReleased = Color.BLACK,
        rawNoteRing = Color.BLACK
    ;

    private final ArrayList<Consumer<JsonObject>> listeners = new ArrayList<>();
    
    /**
     * Initializes a new Instrument Theme Loader and subscribes it to the resource load event.
     * @param resourceRootDir The location of the root resources folder to derive styles from
     * @param instrumentId The ID of the instrument using the resources. Used for logging purposes.
     * @param subjectInstrumentId The ID of the used instrument's resources
     * @param ignoreGlobal When a global resource pack is enabled, defines whether this theme loader ignores it
     */
    public InstrumentThemeLoader(ResourceLocation resourceRootDir,
                                 ResourceLocation instrumentId,
                                 ResourceLocation subjectInstrumentId,
                                 boolean ignoreGlobal) {
        this.resourcesRootDir = resourceRootDir;
        this.instrumentId = instrumentId;
        this.subjectInstrumentId = subjectInstrumentId;
        this.ignoreGlobal = ignoreGlobal;

        LOADERS.add(this);
        addListener(this::loadColorTheme);
    }

    /**
     * Initializes a new Instrument Theme Loader and subscribes it to the resource load event.
     * @param resourceRootDir The location of the root resources folder to derive styles from
     * @param instrumentId The instrument ID
     * @param ignoreGlobal When a global resource pack is enabled, defines whether this theme loader ignores it
     */
    public InstrumentThemeLoader(ResourceLocation resourceRootDir,
                                 ResourceLocation instrumentId,
                                 boolean ignoreGlobal) {
        this(resourceRootDir, instrumentId, instrumentId, ignoreGlobal);
    }

    /**
     * Initializes a new Instrument Theme Loader and subscribes it to the resource load event.
     * @param resourceRootDir The location of the root resources folder to derive styles from
     */
    public InstrumentThemeLoader(ResourceLocation resourceRootDir, ResourceLocation instrumentId) {
        this(resourceRootDir, instrumentId, false);
    }
    /**
     * Initializes a new Instrument Theme Loader and subscribes it to the resource load event.
     * @param instrumentId The ID of the instrument in question,
     * as well as the location of the root resources directory to derive styles from
     */
    public InstrumentThemeLoader(ResourceLocation instrumentId) {
        this(InstrumentResources.getInstrumentRootPath(instrumentId), instrumentId);
    }

    /**
     * @return The shared theme loader of the given instrument, styled from its own directory.
     * A loader first requested after resources loaded is loaded on the spot.
     */
    public static InstrumentThemeLoader of(final ResourceLocation instrumentId) {
        return BY_INSTRUMENT.computeIfAbsent(instrumentId, (id) -> {
            final InstrumentThemeLoader loader = new InstrumentThemeLoader(id);
            if (resourcesLoaded) {
                loader.performReload(Minecraft.getInstance().getResourceManager());
            }

            return loader;
        });
    }

    public static InstrumentThemeLoader fromOther(InstrumentThemeLoader other, ResourceLocation instrumentId) {
        return new InstrumentThemeLoader(
            other.resourcesRootDir,
            instrumentId,
            other.subjectInstrumentId,
            other.ignoreGlobal
        );
    }


    public void addListener(final Consumer<JsonObject> themeLoader) {
        listeners.add(themeLoader);
    }

    @VisibleForTesting
    void loadColorTheme(final JsonObject theme) {
        if (theme.has("note_theme")) {
            LOGGER.warn("Instrument {} uses the removed legacy styler format; its colors will be ignored", instrumentId);
        }

        setPressStatedTheme(theme, "note",
            this::setRawNotePressed, this::setNoteReleased,
            DEF_PRESSED_THEME, Color.BLACK
        );
        setPressStatedTheme(theme, "label",
            this::setLabelPressed, this::setLabelReleased,
            rawNotePressed, Color.BLACK
        );

        setRawNoteRing(getTheme(theme, "note_ring", rawLabelReleased));
    }
    public void setPressStatedTheme(JsonObject theme, String propName,
            Consumer<Color> pressConsumer, Consumer<Color> releaseConsumer,
            Color defPress, Color defRelease) {
        final JsonObject pressThemes = GsonHelper.getAsJsonObject(theme, propName, null);
 
        if (pressThemes == null) {
            pressConsumer.accept(defPress);
            releaseConsumer.accept(defRelease);
            return;
        }

        pressConsumer.accept(getTheme(pressThemes, "pressed", defPress));
        releaseConsumer.accept(getTheme(pressThemes, "released", defRelease));
    }

    /**
     * @param propertyName The name of the RGB array representation within {@code theme}
     * @param def The default value of the theme
     * @return The theme as specified in the RGB array, or the default if 
     * any exception occurred.
     * 
     * @see InstrumentThemeLoader#tryGetProperty
     */
    public Color getTheme(JsonObject theme, String propertyName, Color def) {
        final JsonElement rgbArray = theme.get(propertyName);

        if (rgbArray == null || !rgbArray.isJsonArray())
            return def;

        return tryGetProperty(rgbArray.getAsJsonArray(), (rgb) -> new Color(
            rgb.get(0).getAsInt(), rgb.get(1).getAsInt(), rgb.get(2).getAsInt()
        ), def);
    }
    /**
     * @param <T> The type of property to return
     * @param <J> The type of the json element
     * @param element The element to try and take the value from
     * @param getter The method for getting the desired element
     * @param def The default value of the theme
     * @return Either the value of the getter, or the default if 
     * any exception occurred.
     */
    protected <T, J extends JsonElement> T tryGetProperty(J element, Function<J, T> getter, T def) {
        try {
            return getter.apply(element);
        } catch (Exception e) {
            LOGGER.error("Error retrieving JSON property for {}", instrumentId, e);
            return def;
        }
    }


    private static void subscribeResourcesReloadEvent() {
        final ResourceLocation id = new ResourceLocation(GInstrumentMod.MODID, "instrument_theme_loaders");

        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, new ResourceManagerReloadListener() {
            @Override
            public void onResourceManagerReload(final @NotNull ResourceManager resourceManager) {
                InstrumentThemeLoader.reload(resourceManager);
            }

            /**
             * Forge ignores the registry ID, so the listener names itself for the
             * reload profiler and log. An anonymous class's default name is empty.
             */
            @Override
            public @NotNull String getName() {
                return id.toString();
            }
        }, id);
    }


    //#region File Reading

    private static void reload(final ResourceManager resourceManager) {
        resourcesLoaded = true;
        // A loader created in between may have cached the previous resources
        CACHES.clear();
        updateIsGlobalThemed(resourceManager);

        for (final InstrumentThemeLoader instrumentLoader : LOADERS) {
            instrumentLoader.performReload(resourceManager);
        }

        CACHES.clear();
    }
    private static void updateIsGlobalThemed(final ResourceManager resourceManager) {
        isGlobalThemed = false;
        final Optional<Resource> instrumentsMeta = resourceManager.getResource(INSTRUMENTS_META_LOC);

        if (instrumentsMeta.isEmpty()) {
            LOGGER.warn("No instrument meta found for {}!", INSTRUMENTS_META_LOC);
            return;
        }

        try (final BufferedReader reader = instrumentsMeta.get().openAsReader()) {
            isGlobalThemed = GsonHelper.getAsBoolean(
                GsonHelper.parse(reader),
                "is_global_pack",
                false
            );
        } catch (Exception e) {
            LOGGER.warn("Could not read instrument meta {}; global themes disabled", INSTRUMENTS_META_LOC, e);
        }

        if (isGlobalThemed) {
            LOGGER.info("Instrument global themes enabled; loading all instrument resources from {}", GLOBAL_LOC);
        }
    }

    @VisibleForTesting
    void performReload(final ResourceManager resourceManager) {
        final String logSuffix = " for "+instrumentId;

        final ResourceLocation styleLocation = getStylerLocation();
        JsonObject styleInfo;

        try {
            // If it is already cached, then let it be
            if (CACHES.containsKey(styleLocation)) {
                styleInfo = CACHES.get(styleLocation);

                for (final Consumer<JsonObject> listener : listeners) {
                    listener.accept(styleInfo);
                }

                LOGGER.info("Loaded instrument style from already cached {}{}", styleLocation, logSuffix);
                return;
            }

        } catch (Exception e) {
            LOGGER.error("Met an exception upon loading the instrument styler from {}{}", styleLocation, logSuffix, e);
        }

        // Make sure styler exists
        final Optional<Resource> styler = resourceManager.getResource(styleLocation);
        if (styler.isEmpty()) {
            LOGGER.error("Could not retrieve styler information from {}!", styleLocation);
            return;
        }

        try (final BufferedReader reader = styler.get().openAsReader()) {
            styleInfo = GsonHelper.parse(reader);

            // Call all load listeners on the current loader
            for (final Consumer<JsonObject> listener : listeners) {
                listener.accept(styleInfo);
            }

            CACHES.put(styleLocation, styleInfo);
        } catch (Exception e) {
            LOGGER.error("Met an exception upon loading the instrument styler from {}{}", styleLocation, logSuffix, e);
        }

        LOGGER.info("Loaded and cached instrument style from {}{}", styleLocation, logSuffix);
    }


    public ResourceLocation getResourcesRootDir() {
        return resourcesRootDir;
    }

    public ResourceLocation getStylerLocation() {
        return ((!ignoreGlobal && isGlobalThemed) ? GLOBAL_LOC : getResourcesRootDir())
            .withSuffix("/"+JSON_STYLER_NAME);
    }

    //#endregion


    public Color getRawLabelPressed() {
        return rawLabelPressed;
    }
    public Color getRawLabelReleased() {
        return rawLabelReleased;
    }
    public Color getRawNotePressed() {
        return rawNotePressed;
    }
    public Color getRawNoteReleased() {
        return rawNoteReleased;
    }
    public Color getRawNoteRing() {
        return rawNoteRing;
    }

    public Color labelPressed(final NoteButton noteButton) {
        return rawLabelPressed;
    }
    public void setLabelPressed(Color labelPressed) {
        this.rawLabelPressed = labelPressed;
    }

    public Color labelReleased(final NoteButton noteButton) {
        return rawLabelReleased;
    }
    public void setLabelReleased(Color labelReleased) {
        this.rawLabelReleased = labelReleased;
    }


    public Color notePressed(final NoteButton noteButton) {
        return rawNotePressed;
    }
    public void setRawNotePressed(Color rawNotePressed) {
        this.rawNotePressed = rawNotePressed;
    }

    public Color noteReleased(final NoteButton noteButton) {
        return rawNoteReleased;
    }
    public void setNoteReleased(Color noteReleased) {
        this.rawNoteReleased = noteReleased;
    }


    public Color noteRing(final NoteButton noteButton) {
        return rawNoteRing;
    }
    public void setRawNoteRing(Color noteRingTheme) {
        this.rawNoteRing = noteRingTheme;
    }

}
