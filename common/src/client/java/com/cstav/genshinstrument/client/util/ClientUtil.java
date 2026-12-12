package com.cstav.genshinstrument.client.util;

import java.awt.Color;
import java.awt.Point;

import com.cstav.genshinstrument.client.config.ModClientConfigs;
import com.cstav.genshinstrument.client.keyMaps.InstrumentKeyMappings;
import com.mojang.blaze3d.platform.InputConstants.Key;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.layouts.GridLayout;
import net.minecraft.client.gui.layouts.Layout;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

@Environment(EnvType.CLIENT)
public class ClientUtil {
    public static final int GRID_HORZ_PADDING = 4, GRID_VERT_PADDING = 2;
    /**
     * The range from which players will stop hearing Minecraft's background music on playing
     */
    public static final double STOP_SOUND_DISTANCE = 10;


    /**
     * Stops Minecraft's music if the client desires it and
     * {@code playDistSqr} < {@link ClientUtil#STOP_SOUND_DISTANCE}
     * @param playDistSqr The distance of the played sound from the player
     * @return Whether the music stopped
     */
    public static boolean stopMusicIfClose(final double playDistSqr) {
        if (ModClientConfigs.STOP_MUSIC_ON_PLAY.get() && (playDistSqr < Mth.square(STOP_SOUND_DISTANCE))) {
            Minecraft.getInstance().getMusicManager().stopPlaying();
            return true;
        }

        return false;
    }
    /**
     * Stops Minecraft's music if the client desires it and
     * the player's distance is lesser than the provided position.
     * @param pos The position to check the distance from
     * @return Whether the music stopped
     */
    public static boolean stopMusicIfClose(final BlockPos pos) {
        return stopMusicIfClose(Vec3.atCenterOf(pos).distanceToSqr(Minecraft.getInstance().player.position()));
    }


    private static Boolean onQwerty;
    public static boolean isOnQwerty() {
        if (onQwerty != null)
            return onQwerty;


        final String qwerty = "QWERTY";
        final Key[] keyRow = InstrumentKeyMappings.GRID_INSTRUMENT_MAPPINGS[0];
    
        // Assuming there will be more than 6 entries here
        for (int i = 0; i < qwerty.length(); i++) {
            if (!charEquals(qwerty.charAt(i), keyRow[i].getDisplayName().getString(1).charAt(0)))
                return onQwerty = false;
        }
    
        return onQwerty = true;
    }
    private static boolean charEquals(final char char1, final char char2) {
        return Character.toLowerCase(char1) == Character.toLowerCase(char2);
    }
    
    
    /**
     * @return The point in the center of the described widget
     */
    public static Point getInitCenter(int initX, int initY, int initSize, int currSize) {
        return new Point(
            (initSize - currSize) / 2 + initX,
            (initSize - currSize) / 2 + initY
        );
    }

    /**
     * @return {@code color} as the ARGB int GUI draw calls take to tint what they draw
     */
    public static int argb(final Color color, final float alpha) {
        return ARGB.color(ARGB.as8BitChannel(alpha), color.getRed(), color.getGreen(), color.getBlue());
    }
    /**
     * @return {@code color}, opaque, as the ARGB int GUI draw calls take to tint what they draw
     */
    public static int argb(final Color color) {
        return argb(color, 1);
    }


    public static GridLayout createSettingsGrid() {
        final GridLayout grid = new GridLayout();
        grid.defaultCellSetting()
            .padding(GRID_HORZ_PADDING, GRID_VERT_PADDING)
            .alignVertically(.5f)
            .alignHorizontallyCenter();

        return grid;
    }

    public static void alignGrid(Layout layout, int screenWidth, int screenHeight) {
        layout.arrangeElements();
        FrameLayout.alignInRectangle(layout, 0, 0, screenWidth, screenHeight, 0.5f, 0);
        layout.setY(30);
        layout.arrangeElements();
    }

    public static int lowerButtonsY(int desiredY, int desiredHeight, int screenHeight) {
        return Math.min(desiredY + desiredHeight + 50, screenHeight - 20 - 15);
    }

}
