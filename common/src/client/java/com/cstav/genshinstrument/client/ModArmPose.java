package com.cstav.genshinstrument.client;

import com.cstav.genshinstrument.event.PosePlayerArmEvent.HandType;
import com.cstav.genshinstrument.event.PosePlayerArmEvent.PosePlayerArmEventArgs;
import com.cstav.genshinstrument.util.InstrumentEntityData;

import dev.architectury.event.EventResult;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.geom.ModelPart;

@Environment(EnvType.CLIENT)
public final class ModArmPose {
    private ModArmPose() {}

    public static final float HAND_HEIGHT_ROT = .9f;

    public static EventResult poseForItemInstrument(final PosePlayerArmEventArgs args) {
        final ModelPart arm = args.arm();
        if (args.hand() == HandType.LEFT) {
            arm.xRot = -HAND_HEIGHT_ROT;
            arm.zRot = 0.85f;
        } else {
            arm.xRot = -HAND_HEIGHT_ROT;
            arm.zRot = -0.35f;
        }

        return EventResult.interruptFalse();
    }

    public static EventResult poseForBlockInstrument(final PosePlayerArmEventArgs args) {
        args.arm().xRot = -HAND_HEIGHT_ROT;

        return EventResult.interruptFalse();
    }


    /**Applies the default*/
    private static void defRightWind(ModelPart arm) {
        arm.xRot = -1.5f;
        arm.zRot = -0.35f;
        arm.yRot = -0.5f;
    }
    private static void defLeftWind(ModelPart arm) {
        arm.xRot = -1.5f;
        arm.zRot = 0.55f;
        arm.yRot = 0.5f;
    }

    public static EventResult poseForWindInstrument(final PosePlayerArmEventArgs args) {
        if (!InstrumentEntityData.isOpen(args.player()) || !InstrumentEntityData.isItem(args.player()))
			return EventResult.pass();

        if (args.hand() == HandType.RIGHT) {
            defRightWind(args.arm());
        } else {
            defLeftWind(args.arm());
        }

        return EventResult.interruptFalse();
    }

    public static EventResult poseForNightwindHornInstrument(final PosePlayerArmEventArgs args) {
        if (args.hand() == HandType.RIGHT) {
            defRightWind(args.arm());

            args.model().leftArm.xRot = -1.65f;
            args.model().leftArm.zRot = -0.1f;
            args.model().leftArm.yRot = -0.1f;
        } else {
            defLeftWind(args.arm());

            args.model().rightArm.xRot = -1.65f;
            args.model().rightArm.zRot = 0.1f;
            args.model().rightArm.yRot = 0;
        }

        return EventResult.interruptFalse();
    }

}