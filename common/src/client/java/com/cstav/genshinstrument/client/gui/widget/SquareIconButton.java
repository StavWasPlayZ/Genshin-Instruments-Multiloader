package com.cstav.genshinstrument.client.gui.widget;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

public class SquareIconButton extends Button {
    private static final int ICON_MARGIN = 1;

    private final Identifier icon;

    public SquareIconButton(int x, int y, int size, Identifier icon, OnPress onPress) {
        super(x, y, size, size, CommonComponents.EMPTY, onPress, Button.DEFAULT_NARRATION);
        this.icon = icon;
    }
    public SquareIconButton(int x, int y, Identifier icon, OnPress onPress) {
        this(x, y, DEFAULT_HEIGHT, icon, onPress);
    }

    /**
     * @return The icon to render now
     */
    protected Identifier getIcon() {
        return icon;
    }

    @Override
    protected void extractContents(@NotNull GuiGraphicsExtractor pGuiGraphics, int pMouseX, int pMouseY, float pPartialTick) {
        extractDefaultSprite(pGuiGraphics);

        final int size = getHeight() - ICON_MARGIN;
        pGuiGraphics.blit(
            RenderPipelines.GUI_TEXTURED, getIcon(),
            getX() + ICON_MARGIN, getY() + ICON_MARGIN,

            0, 0,
            size, size,
            size, size
        );
    }
}
