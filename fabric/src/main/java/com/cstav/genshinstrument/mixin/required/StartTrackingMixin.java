package com.cstav.genshinstrument.mixin.required;

import com.cstav.genshinstrument.event.StartTrackingEntityEvent;
import com.cstav.genshinstrument.event.StartTrackingEntityEvent.StartTrackingEntityEventArgs;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fires {@link StartTrackingEntityEvent} on Fabric.
 * At the tail, so after the spawn packet - unlike Fabric API's {@code START_TRACKING}.
 */
@Mixin(ServerEntity.class)
public abstract class StartTrackingMixin {

    @Final
    @Shadow
    private Entity entity;

    @Inject(at = @At("TAIL"), method = "addPairing")
    private void onStartTracking(final ServerPlayer player, final CallbackInfo info) {
        StartTrackingEntityEvent.EVENT.invoker().onStartTracking(
            new StartTrackingEntityEventArgs(entity, player)
        );
    }

}
