package com.cstav.genshinstrument.forge.client;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.event.PosePlayerArmEvent;
import com.cstav.genshinstrument.event.PosePlayerArmEvent.HandType;
import com.cstav.genshinstrument.event.PosePlayerArmEvent.PosePlayerArmEventArgs;
import com.cstav.genshinstrument.util.InstrumentEntityData;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fires {@link PosePlayerArmEvent} on Forge
 */
@Mod.EventBusSubscriber(
    modid = GInstrumentMod.MODID,
    bus = Mod.EventBusSubscriber.Bus.FORGE,
    value = Dist.CLIENT
)
public class ForgeArmPoseBridge {
    private static final ArmPose
        HOOK_ONE_HANDED = ArmPose.create("genshinstrument_pose_hook", false, ForgeArmPoseBridge::transform),
        HOOK_TWO_HANDED = ArmPose.create("genshinstrument_pose_hook_two_handed", true, ForgeArmPoseBridge::transform)
    ;

    private static HumanoidModel<?> hookedModel;
    private static ArmPose originalLeft, originalRight;


    @SubscribeEvent
    public static void onPrePlayerRender(final RenderPlayerEvent.Pre event) {
        final Player player = event.getEntity();
        if (!InstrumentEntityData.isOpen(player))
            return;

        final PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();

        hookedModel = model;
        originalLeft = model.leftArmPose;
        originalRight = model.rightArmPose;

        model.leftArmPose = hookFor(originalLeft);
        model.rightArmPose = hookFor(originalRight);
    }

    private static ArmPose hookFor(final ArmPose original) {
        return original.isTwoHanded() ? HOOK_TWO_HANDED : HOOK_ONE_HANDED;
    }


    @SuppressWarnings("unchecked")
    private static void transform(final HumanoidModel<?> rawModel, final LivingEntity entity, final HumanoidArm arm) {
        final HumanoidModel<LivingEntity> model = (HumanoidModel<LivingEntity>) rawModel;
        final boolean isLeft = (arm == HumanoidArm.LEFT);

        if (entity instanceof Player player) {
            final PosePlayerArmEventArgs args = new PosePlayerArmEventArgs(
                player, (HumanoidModel<Player>) rawModel,
                isLeft ? HandType.LEFT : HandType.RIGHT,
                isLeft ? model.leftArm : model.rightArm
            );
            PosePlayerArmEvent.EVENT.invoker().triggered(args);

            if (args.isCanceled())
                return;
        }

        // No listener claimed this arm (or the entity isn't a player, so none was asked).
        // Hand it back to its original pose and let vanilla pose it as usual.
        poseVanilla(model, entity, isLeft);
    }

    /**
     * Restores the arm's original pose and lets vanilla pose it.
     * <p>
     * Restoring first also stops {@code poseXArm}'s default branch from re-entering
     * {@link #transform}.
     */
    private static void poseVanilla(final HumanoidModel<LivingEntity> model, final LivingEntity entity, final boolean isLeft) {
        // The saved originals belong to hookedModel only
        if (model != hookedModel)
            return;

        if (isLeft) {
            model.leftArmPose = originalLeft;
            model.poseLeftArm(entity);
        } else {
            model.rightArmPose = originalRight;
            model.poseRightArm(entity);
        }
    }
}
