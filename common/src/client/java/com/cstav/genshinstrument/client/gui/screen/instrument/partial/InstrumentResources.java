package com.cstav.genshinstrument.client.gui.screen.instrument.partial;

import com.cstav.genshinstrument.GInstrumentMod;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.resources.ResourceLocation;

/**
 * Locates the textures and the theme of an instrument.
 */
@Environment(EnvType.CLIENT)
public class InstrumentResources {
    private final ResourceLocation instrumentId;
    private final ResourceLocation sourceId;
    private final InstrumentThemeLoader themeLoader;

    /**
     * @param instrumentId The ID of the instrument
     * @param sourceId The ID of the instrument whose resource directory is used
     * @param themeLoader The theme of the instrument
     */
    public InstrumentResources(ResourceLocation instrumentId, ResourceLocation sourceId, InstrumentThemeLoader themeLoader) {
        this.instrumentId = instrumentId;
        this.sourceId = sourceId;
        this.themeLoader = themeLoader;
    }
    /**
     * Uses the resource directory of the instrument the theme loader is styling
     */
    public InstrumentResources(ResourceLocation instrumentId, InstrumentThemeLoader themeLoader) {
        this(instrumentId, themeLoader.subjectInstrumentId, themeLoader);
    }

    /**
     * @return The resources of the given instrument, taken from its own directory
     */
    public static InstrumentResources of(final ResourceLocation instrumentId) {
        return new InstrumentResources(instrumentId, InstrumentThemeLoader.of(instrumentId));
    }


    public ResourceLocation instrumentId() {
        return instrumentId;
    }
    /**
     * @return The ID of the instrument whose resource directory is used
     */
    public ResourceLocation sourceId() {
        return sourceId;
    }
    public InstrumentThemeLoader themeLoader() {
        return themeLoader;
    }

    public String modId() {
        return instrumentId.getNamespace();
    }


    /**
     * @return The path of the root directory of the mod
     */
    public static String getGlobalRootPath() {
        return "textures/gui/genshinstrument/";
    }
    public static ResourceLocation getInternalResourceFromGlob(final String path) {
        return new ResourceLocation(GInstrumentMod.MODID, getGlobalRootPath() + path);
    }

    public static ResourceLocation getInstrumentRootPath(final ResourceLocation instrumentId) {
        return instrumentId.withPath(getGlobalRootPath() + "instrument/" + instrumentId.getPath());
    }

    /**
     * @return The resource laid inside of the instruments' directory
     */
    public ResourceLocation getResourceFromGlob(final String path) {
        return sourceId.withPath(getGlobalRootPath() + "instrument/" + path);
    }

    /**
     * Gets the resource path under this instrument.
     * It will usually be {@code textures/gui/genshinstrument/instrument/<instrument>/}.
     * {@code instrument} is as specified by {@link #sourceId()}.
     */
    public String getPath() {
        return getGlobalRootPath() + "instrument/" + sourceId.getPath() + "/";
    }

    /**
     * @param path The desired path to obtain from the instrument's root directory
     * @param considerGlobal If {@link InstrumentThemeLoader#isGlobalThemed() a global resource pack is enabled}, take the resource from there
     * @return The resource contained in this instrument's root directory
     */
    public ResourceLocation getResourceFromRoot(final String path, final boolean considerGlobal) {
        return (considerGlobal && InstrumentThemeLoader.isGlobalThemed())
            ? InstrumentThemeLoader.GLOBAL_LOC.withSuffix("/" + path)
            : sourceId.withPath(getPath() + path);
    }
    /**
     * Gets The desired path to obtain from either the instrument's root or global directory.
     * The global directory will be used if {@link InstrumentThemeLoader#isGlobalThemed()} is true.
     * @return The resource contained in this instrument's root directory
     */
    public ResourceLocation getResourceFromRoot(final String path) {
        return getResourceFromRoot(path, true);
    }
}
