package com.cstav.genshinstrument.forge.event;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.event.ClientEvents;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.GameShuttingDownEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Routes Forge's client lifecycle events into common's handlers.
 */
@Mod.EventBusSubscriber(
    bus = Mod.EventBusSubscriber.Bus.FORGE,
    modid = GInstrumentMod.MODID,
    value = Dist.CLIENT
)
public class ForgeClientGameEventBridge {

    @SubscribeEvent
    public static void onClientTick(final TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.START)
            return;

        ClientEvents.onClientTick(Minecraft.getInstance());
    }

    /**
     * Releases held notes when a level goes away. This mirrors the previous Forge
     * build, which also used LevelEvent.Unload here. Note it is a slightly wider
     * trigger than Fabric's ServerWorldEvents.UNLOAD.
     */
    @SubscribeEvent
    public static void onLevelUnload(final LevelEvent.Unload event) {
        ClientEvents.onLevelUnload();
    }

    @SubscribeEvent
    public static void onGameShutdown(final GameShuttingDownEvent event) {
        ClientEvents.onGameShutdown();
    }

}
