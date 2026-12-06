package com.cstav.genshinstrument.neoforge;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.event.StartTrackingEntityEvent;
import com.cstav.genshinstrument.event.StartTrackingEntityEvent.StartTrackingEntityEventArgs;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Fires {@link StartTrackingEntityEvent} on NeoForge.
 * NeoForge's event already fires after the spawn packet.
 */
@EventBusSubscriber(modid = GInstrumentMod.MODID)
public final class NeoForgeStartTrackingBridge {
    private NeoForgeStartTrackingBridge() {}

    @SubscribeEvent
    public static void onStartTracking(final PlayerEvent.StartTracking event) {
        StartTrackingEntityEvent.EVENT.invoker().onStartTracking(new StartTrackingEntityEventArgs(
            event.getTarget(), (ServerPlayer) event.getEntity()
        ));
    }

}
