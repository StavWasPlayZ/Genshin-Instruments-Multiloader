package com.cstav.genshinstrument.client;

import com.cstav.genshinstrument.block.partial.AbstractInstrumentBlock;
import com.cstav.genshinstrument.item.InstrumentItem;
import com.cstav.genshinstrument.item.ItemPoseModifier;
import com.cstav.genshinstrument.item.NightwindHornItem;
import com.cstav.genshinstrument.item.WindInstrumentItem;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * The arm pose of each instrument, keyed by its item or block class.
 * A lookup walks up the class hierarchy, so a subclass keeps its parent's pose
 * until it registers its own.
 */
@Environment(EnvType.CLIENT)
public class InstrumentArmPoses {

    private static final Map<Class<?>, ItemPoseModifier> POSES = new HashMap<>();

    static {
        register(InstrumentItem.class, ModArmPose::poseForItemInstrument);
        register(WindInstrumentItem.class, ModArmPose::poseForWindInstrument);
        register(NightwindHornItem.class, ModArmPose::poseForNightwindHornInstrument);
        register(AbstractInstrumentBlock.class, ModArmPose::poseForBlockInstrument);
    }

    public static void register(final Class<?> instrumentType, final ItemPoseModifier pose) {
        POSES.put(instrumentType, pose);
    }

    /**
     * @return The pose of the given item or block class, or of its nearest registered superclass
     */
    public static Optional<ItemPoseModifier> get(final Class<?> instrumentType) {
        for (Class<?> type = instrumentType; type != null; type = type.getSuperclass()) {
            final ItemPoseModifier pose = POSES.get(type);
            if (pose != null)
                return Optional.of(pose);
        }

        return Optional.empty();
    }

}
