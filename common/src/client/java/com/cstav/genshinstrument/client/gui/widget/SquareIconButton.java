package com.cstav.genshinstrument.client.gui.widget;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

public class SquareIconButton extends Button {
    private static final int ICON_MARGIN = 1;

    private final ResourceLocation icon;

    public SquareIconButton(int x, int y, int size, ResourceLocation icon, OnPress onPress) {
        super(x, y, size, size, CommonComponents.EMPTY, onPress, Button.DEFAULT_NARRATION);
        this.icon = icon;
    }
    public SquareIconButton(int x, int y, ResourceLocation icon, OnPress onPress) {
        this(x, y, DEFAULT_HEIGHT, icon, onPress);
    }

    /**
     * @return The icon to render now
     */
    protected ResourceLocation getIcon() {
        return icon;
    }

    @Override
    protected void renderWidget(@NotNull GuiGraphics pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        super.renderWidget(pGuiGraphics, pMouseX, pMouseY, pPartialTick);

        final int size = getHeight() - ICON_MARGIN;
        pGuiGraphics.blit(
            getIcon(),
            getX() + ICON_MARGIN, getY() + ICON_MARGIN,

            0, 0,
            size, size,
            size, size
        );
    }
}
