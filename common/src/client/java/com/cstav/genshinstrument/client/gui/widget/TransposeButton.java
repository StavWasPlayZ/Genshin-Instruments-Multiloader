package com.cstav.genshinstrument.client.gui.widget;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.Transposition;
import com.cstav.genshinstrument.client.keyMaps.InstrumentKeyMappings;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.NotNull;

/**
 * A button cycling an instrument's transposition between up, down and none.
 */
public class TransposeButton extends SquareIconButton {
    private static final String SPRITE_LOC = "textures/gui/sprites/icon/transpose/";
    private static final Identifier
        ICON_0 = sprite("0"),
        ICON_UP = sprite("up"),
        ICON_DOWN = sprite("down")
    ;

    private final Transposition transposition;

    public TransposeButton(int x, int y, Transposition transposition) {
        super(x, y, ICON_0, (ignore) -> {});
        this.transposition = transposition;

        setTooltip(Tooltip.create(transpositionHint()));
    }

    private static Identifier sprite(final String name) {
        return GInstrumentMod.loc(SPRITE_LOC + name + ".png");
    }

    private static Component transpositionHint() {
        return keyHint("transpose_up", InstrumentKeyMappings.TRANSPOSE_UP_MODIFIER)
            .append("\n")
            .append(keyHint("transpose_down", InstrumentKeyMappings.TRANSPOSE_DOWN_MODIFIER));
    }

    private static MutableComponent keyHint(final String name, final KeyMapping key) {
        return Component.translatable(GInstrumentMod.MODID + ".hint." + name, key.getTranslatedKeyMessage());
    }

    @Override
    public void onPress(@NotNull InputWithModifiers input) {
        final int nextOffset = getNextTransposeOffset();

        transposition.resetTransposition();
        if (nextOffset == 1) {
            transposition.transposeUp();
        } else if (nextOffset == -1) {
            transposition.transposeDown();
        }

        super.onPress(input);
    }

    private int getNextTransposeOffset() {
        return switch (transposition.getTransposeOffset()) {
            case 0 -> 1;
            case 1 -> -1;
            default -> 0;
        };
    }

    @Override
    protected Identifier getIcon() {
        return switch (transposition.getTransposeOffset()) {
            case 1 -> ICON_UP;
            case -1 -> ICON_DOWN;
            default -> ICON_0;
        };
    }
}
