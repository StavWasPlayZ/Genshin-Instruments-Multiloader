package com.cstav.genshinstrument.neoforge.client;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.event.PosePlayerArmEvent;
import com.cstav.genshinstrument.event.PosePlayerArmEvent.HandType;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * Fires {@link PosePlayerArmEvent} on NeoForge
 * <p>
 * While a player has an instrument open, their render state's arm poses are swapped for hook poses
 * whose transformer fires the event. An arm no listener claims gets its original pose back,
 * and vanilla poses it.
 * <p>
 * The hook poses are enum extensions, declared in {@code META-INF/enumextensions.json}.
 */
@EventBusSubscriber(modid = GInstrumentMod.MODID, value = Dist.CLIENT)
public final class NeoForgeArmPoseBridge {
    private NeoForgeArmPoseBridge() {}

    // Read by the enum extensions; ArmPose's constructor arguments (twoHanded, affectsOffhandPose, transformer).
    // One per flag combination, so the hooked pose orders the arms as the original would.
    public static final EnumProxy<ArmPose>
        HOOK = hookProxy(false, false),
        HOOK_TWO_HANDED = hookProxy(true, false),
        HOOK_AFFECTS_OFFHAND = hookProxy(false, true),
        HOOK_TWO_HANDED_AFFECTS_OFFHAND = hookProxy(true, true)
    ;

    private static EnumProxy<ArmPose> hookProxy(final boolean twoHanded, final boolean affectsOffhandPose) {
        return new EnumProxy<>(ArmPose.class, twoHanded, affectsOffhandPose, (IArmPoseTransformer) NeoForgeArmPoseBridge::transform);
    }

    /**
     * The arm poses a hooked render state had before hooking
     */
    private record OriginalPoses(ArmPose left, ArmPose right) {}
    private static final ContextKey<OriginalPoses> ORIGINAL_POSES = new ContextKey<>(GInstrumentMod.loc("original_arm_poses"));


    @SubscribeEvent
    @SuppressWarnings({"unchecked", "RedundantCast"})
    public static void onRegisterRenderStateModifiers(final RegisterRenderStateModifiersEvent event) {
        // AvatarRenderer's entity type is an intersection a type token can't spell, so register by raw class.
        // It covers every avatar (players and mannequins), hence the Avatar parameter.
        event.registerEntityModifier(
            (Class<? extends EntityRenderer<? extends Avatar, ? extends AvatarRenderState>>) (Class<?>) AvatarRenderer.class,
            NeoForgeArmPoseBridge::hookArmPoses
        );
    }

    private static void hookArmPoses(final Avatar avatar, final AvatarRenderState state) {
        if (!(avatar instanceof Player player) || !InstrumentEntityData.isOpen(player)) {
            state.setRenderData(ORIGINAL_POSES, null);
            return;
        }

        state.setRenderData(ORIGINAL_POSES, new OriginalPoses(state.leftArmPose, state.rightArmPose));
        state.leftArmPose = hookFor(state.leftArmPose);
        state.rightArmPose = hookFor(state.rightArmPose);
    }

    private static ArmPose hookFor(final ArmPose original) {
        final EnumProxy<ArmPose> hook;
        if (original.isTwoHanded()) {
            hook = original.affectsOffhandPose() ? HOOK_TWO_HANDED_AFFECTS_OFFHAND : HOOK_TWO_HANDED;
        } else {
            hook = original.affectsOffhandPose() ? HOOK_AFFECTS_OFFHAND : HOOK;
        }
        return hook.getValue();
    }


    private static void transform(final HumanoidModel<?> model, final HumanoidRenderState state, final HumanoidArm arm) {
        final boolean isLeft = (arm == HumanoidArm.LEFT);

        if (PosePlayerArmEvent.fire(model, state, isLeft ? HandType.LEFT : HandType.RIGHT))
            return;

        // No listener claimed this arm. Hand it back to its original pose and let vanilla pose it as usual.
        poseVanilla(model, state, isLeft);
    }

    /**
     * Restores the arm's original pose and lets vanilla pose it.
     * <p>
     * Restoring first also stops {@code poseXArm}'s default branch from re-entering
     * {@link #transform}.
     */
    @SuppressWarnings("unchecked")
    private static void poseVanilla(final HumanoidModel<?> rawModel, final HumanoidRenderState state, final boolean isLeft) {
        final OriginalPoses originals = state.getRenderData(ORIGINAL_POSES);
        if (originals == null)
            return;

        // Only ever called back with the state the model is posing
        final HumanoidModel<HumanoidRenderState> model = (HumanoidModel<HumanoidRenderState>) rawModel;
        if (isLeft) {
            state.leftArmPose = originals.left();
            model.poseLeftArm(state);
        } else {
            state.rightArmPose = originals.right();
            model.poseRightArm(state);
        }
    }
}
