package com.cstav.genshinstrument.item;

import com.cstav.genshinstrument.client.InstrumentArmPoses;
import com.cstav.genshinstrument.event.PosePlayerArmEvent.PosePlayerArmEventArgs;
import dev.architectury.event.EventResult;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * Poses the player's arms while an instrument is open.
 * Registered per instrument class through {@link InstrumentArmPoses}.
 */
@Environment(EnvType.CLIENT)
@FunctionalInterface
public interface ItemPoseModifier {
    
    /**
     * @return {@link EventResult#interruptFalse()} once the arm is posed, otherwise {@link EventResult#pass()}
     */
    @Environment(EnvType.CLIENT)
    EventResult onPosePlayerArm(final PosePlayerArmEventArgs args);

}
