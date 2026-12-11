package com.cstav.genshinstrument.mixin.optional;

import com.cstav.genshinstrument.event.PosePlayerArmEvent;
import com.cstav.genshinstrument.event.PosePlayerArmEvent.HandType;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class InstrumentAnimMixin {

	@Unique
	private HumanoidModel<?> genshinstrument$self() {
		return (HumanoidModel<?>) (Object) this;
	}


	@Inject(at = @At("HEAD"), method = "poseLeftArm", cancellable = true)
	private void injectLeftArmPose(final HumanoidRenderState renderState, final CallbackInfo info) {
		if (PosePlayerArmEvent.fire(genshinstrument$self(), renderState, HandType.LEFT)) {
			info.cancel();
		}
	}

	@Inject(at = @At("HEAD"), method = "poseRightArm", cancellable = true)
	private void injectRightArmPose(final HumanoidRenderState renderState, final CallbackInfo info) {
		if (PosePlayerArmEvent.fire(genshinstrument$self(), renderState, HandType.RIGHT)) {
			info.cancel();
		}
	}

}
