package com.cstav.genshinstrument.event;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import dev.architectury.event.EventResult;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

@Environment(EnvType.CLIENT)
@FunctionalInterface
public interface PosePlayerArmEvent {
    Event<PosePlayerArmEvent> EVENT = EventFactory.createEventResult();

    /**
     * @return {@link EventResult#interruptFalse()} once the arm is posed, which skips
     * vanilla's posing and any further listeners; otherwise {@link EventResult#pass()}
     */
    EventResult onPosePlayerArm(PosePlayerArmEventArgs args);

    /**
     * Fires this event for an arm of a humanoid model about to be posed.
     * <p>
     * anything that is not a player in the client's level is not reported.
     *
     * @return Whether a listener posed the arm. If so, vanilla's posing is skipped.
     */
    static boolean fire(final HumanoidModel<?> model, final HumanoidRenderState state, final HandType hand) {
        if (!(state instanceof AvatarRenderState avatarState))
            return false;

        final Level level = Minecraft.getInstance().level;
        if (level == null)
            return false;
        if (!(level.getEntity(avatarState.id) instanceof Player player))
            return false;

        final ModelPart arm = (hand == HandType.LEFT) ? model.leftArm : model.rightArm;
        return EVENT.invoker().onPosePlayerArm(new PosePlayerArmEventArgs(model, player, hand, arm)).isFalse();
    }

    @Environment(EnvType.CLIENT)
    record PosePlayerArmEventArgs(
        HumanoidModel<?> model,
        Player player,
        HandType hand,
        ModelPart arm
    ) {
        @SuppressWarnings("unused")
        public PosePlayerArmEventArgs(Player player, HumanoidModel<?> model, HandType hand, ModelPart arm) {
            this(model, player, hand, arm);
        }
    }

    @Environment(EnvType.CLIENT)
    enum HandType {
        LEFT, RIGHT
    }
}
