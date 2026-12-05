package com.cstav.genshinstrument.client.keyMaps;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.client.gui.screen.instrument.partial.grid.GridInstrumentScreen;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.InputConstants.Key;
import com.mojang.blaze3d.platform.InputConstants.Type;

import dev.architectury.registry.client.keymappings.KeyMappingRegistry;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;

@Environment(EnvType.CLIENT)
public class InstrumentKeyMappings {
    /**
     * The translation key prefix of GI's key mappings
     */
    public static final String KEY_PREFIX = GInstrumentMod.MODID+".keymaps";
    /**
     * The category of GI's key mappings. Each loader module registers it:
     * vanilla's registration is deprecated on NeoForge in favour of its own event.
     */
    public static final KeyMapping.Category CATEGORY = new KeyMapping.Category(GInstrumentMod.loc("keymaps"));
    
    public static void load() {}

    /**
     * Only read while an instrument screen is open. The NeoForge module scopes their
     * conflict context to that.
     */
    public static final KeyMapping
        TRANSPOSE_UP_MODIFIER = register(
            new KeyMapping(KEY_PREFIX+".transpose_up_modifier",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_RALT
            , CATEGORY)
        ),
        TRANSPOSE_DOWN_MODIFIER = register(
            new KeyMapping(KEY_PREFIX+".transpose_down_modifier",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_LALT
            , CATEGORY)
        )
    ;

    
    private static KeyMapping register(final KeyMapping key) {
        KeyMappingRegistry.register(key);
        return key;
    }


    /* --------------- Builtin Keys --------------- */
    
    public static final Key[][] GRID_INSTRUMENT_MAPPINGS = createInstrumentMaps(new int[][] {
        {
            InputConstants.KEY_Q, InputConstants.KEY_W, InputConstants.KEY_E, InputConstants.KEY_R,
            InputConstants.KEY_T, InputConstants.KEY_Y, InputConstants.KEY_U, InputConstants.KEY_I
        },
        {
            InputConstants.KEY_A, InputConstants.KEY_S, InputConstants.KEY_D, InputConstants.KEY_F,
            InputConstants.KEY_G, InputConstants.KEY_H, InputConstants.KEY_J, InputConstants.KEY_K
        },
        {
            InputConstants.KEY_Z, InputConstants.KEY_X, InputConstants.KEY_C, InputConstants.KEY_V,
            InputConstants.KEY_B, InputConstants.KEY_N, InputConstants.KEY_M, InputConstants.KEY_COMMA
        }
    });

    // Glorious drum
    public static final GlriousDrumKeys
        DON = new GlriousDrumKeys(InputConstants.KEY_S, InputConstants.KEY_K),
        KA = new GlriousDrumKeys(InputConstants.KEY_A, InputConstants.KEY_L)
    ;

    @Environment(EnvType.CLIENT)
    public static final class GlriousDrumKeys {
        public final Key left, right;

        private GlriousDrumKeys(final int left, final int right) {
            this.left = create(left);
            this.right = create(right);
        }

        public Key getKey(final boolean isRight) {
            return isRight ? right : left;
        }
    }



    /**
     * Creates a grid of keys.
     * used by {@link GridInstrumentScreen} for managing keyboard input.
     * @param keyCodes A 2D array representing a key grid. Each cell should correspond to a note.
     * The values are keyboard scancodes, such as {@link InputConstants#KEY_Q}.
     * @return A 2D key array as described in {@code keyCodes}.
     */
    public static Key[][] createInstrumentMaps(final int[][] keyCodes) {
        final int rows = keyCodes[0].length, columns = keyCodes.length;

        final Key[][] result = new Key[columns][rows];
        for (int i = 0; i < columns; i++) {
            for (int j = 0; j < rows; j++) {
                result[i][j] = create(keyCodes[i][j]);
            }
        }

        return result;
    }

    private static Key create(final int keyCode) {
        return Type.KEYBOARD.getOrCreate(keyCode);
    }

}
