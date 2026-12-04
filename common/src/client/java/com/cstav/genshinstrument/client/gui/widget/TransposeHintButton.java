package com.cstav.genshinstrument.client.gui.widget;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.keyMaps.InstrumentKeyMappings;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * A hint button telling the keys that transpose an instrument
 */
public class TransposeHintButton extends SquareIconButton {
    private static final ResourceLocation ICON =
        new ResourceLocation(GInstrumentMod.MODID, "textures/gui/sprites/icon/transpose.png");

    public TransposeHintButton(int x, int y) {
        super(x, y, ICON, (ignore) -> {});
        setTooltip(Tooltip.create(transpositionHint()));
    }

    private static Component transpositionHint() {
        return keyHint("transpose_up", InstrumentKeyMappings.TRANSPOSE_UP_MODIFIER)
            .append("\n")
            .append(keyHint("transpose_down", InstrumentKeyMappings.TRANSPOSE_DOWN_MODIFIER));
    }

    private static MutableComponent keyHint(final String name, final KeyMapping key) {
        return Component.translatable(GInstrumentMod.MODID + ".hint." + name, key.getTranslatedKeyMessage());
    }

    // No press behavior, so disable focus & sound
    @Override
    public void playDownSound(@NotNull SoundManager soundManager) {}

    @Override
    public void setFocused(boolean focused) {}
}
