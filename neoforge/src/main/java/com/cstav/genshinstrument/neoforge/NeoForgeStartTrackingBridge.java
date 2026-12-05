package com.cstav.genshinstrument.forge;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.event.StartTrackingEntityEvent;
import com.cstav.genshinstrument.event.StartTrackingEntityEvent.StartTrackingEntityEventArgs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fires {@link StartTrackingEntityEvent} on Forge.
 * Forge's event already fires after the spawn packet.
 */
@Mod.EventBusSubscriber(modid = GInstrumentMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class ForgeStartTrackingBridge {

    @SubscribeEvent
    public static void onStartTracking(final PlayerEvent.StartTracking event) {
        StartTrackingEntityEvent.EVENT.invoker().onStartTracking(new StartTrackingEntityEventArgs(
            event.getTarget(), (ServerPlayer) event.getEntity()
        ));
    }

}
