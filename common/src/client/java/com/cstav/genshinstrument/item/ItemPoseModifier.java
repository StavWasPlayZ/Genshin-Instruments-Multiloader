package com.cstav.genshinstrument.item;

import com.cstav.genshinstrument.client.InstrumentArmPoses;
import com.cstav.genshinstrument.event.PosePlayerArmEvent.PosePlayerArmEventArgs;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Poses the player's arms while an instrument is open.
 * Registered per instrument class through {@link InstrumentArmPoses}.
 */
@Environment(EnvType.CLIENT)
@FunctionalInterface
public interface ItemPoseModifier {

    void onPosePlayerArm(final PosePlayerArmEventArgs args);

}
