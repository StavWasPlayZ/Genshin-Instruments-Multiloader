package com.cstav.genshinstrument.client.gui.widget;

import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

public class IconToggleButton extends SquareIconButton {
    protected boolean enabled = false;
    private final Identifier iconEnabled, iconDisabled;

    public IconToggleButton(int x, int y, int size,
                            Identifier iconEnabled, Identifier iconDisabled,
                            OnPress onPress) {
        super(x, y, size, iconDisabled, onPress);

        this.iconDisabled = iconDisabled;
        this.iconEnabled = iconEnabled;
    }
    public IconToggleButton(int x, int y, Identifier iconEnabled, Identifier iconDisabled, OnPress onPress) {
        this(x, y, DEFAULT_HEIGHT, iconEnabled, iconDisabled, onPress);
    }
    public IconToggleButton(int x, int y, Identifier iconEnabled, Identifier iconDisabled) {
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
    protected Identifier getIcon() {
        return enabled ? iconEnabled : iconDisabled;
    }

    @Override
    public void onPress(@NotNull InputWithModifiers input) {
        toggle();
        super.onPress(input);
    }
}
