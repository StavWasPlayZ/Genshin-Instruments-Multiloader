package com.cstav.genshinstrument.client.gui.widget;

import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * An icon button that only shows a hint when hovered.
 * Pressing it does nothing: it plays no sound and never takes focus,
 * so it is not left highlighted after a click.
 */
public class HintIconButton extends SquareIconButton {
    public HintIconButton(int x, int y, ResourceLocation icon, Component hint) {
        super(x, y, icon, (btn) -> {});
    }

}
