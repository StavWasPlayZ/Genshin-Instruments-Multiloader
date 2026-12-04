package com.cstav.genshinstrument.client.gui.widget;

import net.minecraft.resources.ResourceLocation;

public class IconToggleButton extends SquareIconButton {
    protected boolean enabled = false;
    private final ResourceLocation iconEnabled, iconDisabled;

    public IconToggleButton(int x, int y, int size,
                            ResourceLocation iconEnabled, ResourceLocation iconDisabled,
                            OnPress onPress) {
        super(x, y, size, iconDisabled, onPress);

        this.iconDisabled = iconDisabled;
        this.iconEnabled = iconEnabled;
    }
    public IconToggleButton(int x, int y, ResourceLocation iconEnabled, ResourceLocation iconDisabled, OnPress onPress) {
        this(x, y, DEFAULT_HEIGHT, iconEnabled, iconDisabled, onPress);
    }
    public IconToggleButton(int x, int y, ResourceLocation iconEnabled, ResourceLocation iconDisabled) {
        this(x, y, iconEnabled, iconDisabled, (idc) -> {});
    }

    public boolean enabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }
    /**
     * Toggles the value of {@link IconToggleButton#enabled}
     */
    public void toggle() {
        setEnabled(!enabled);
    }

    @Override
    protected ResourceLocation getIcon() {
        return enabled ? iconEnabled : iconDisabled;
    }

    @Override
    public void onPress() {
        toggle();
        super.onPress();
    }
}
