package com.cstav.genshinstrument.event;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import dev.architectury.event.EventResult;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.player.Player;

@Environment(EnvType.CLIENT)
@FunctionalInterface
public interface PosePlayerArmEvent {
    Event<PosePlayerArmEvent> EVENT = EventFactory.createEventResult();

    /**
     * @return {@link EventResult#interruptFalse()} once the arm is posed, which skips
     * vanilla's posing and any further listeners; otherwise {@link EventResult#pass()}
     */
    EventResult onPosePlayerArm(PosePlayerArmEventArgs args);

    @Environment(EnvType.CLIENT)
        record PosePlayerArmEventArgs(
            HumanoidModel<Player> model,
            Player player,
            HandType hand,
            ModelPart arm
    ) {
        public PosePlayerArmEventArgs(Player player, HumanoidModel<Player> model, HandType hand, ModelPart arm) {
            this(model, player, hand, arm);
        }
    }

    @Environment(EnvType.CLIENT)
    enum HandType {
        LEFT, RIGHT
    }
}
