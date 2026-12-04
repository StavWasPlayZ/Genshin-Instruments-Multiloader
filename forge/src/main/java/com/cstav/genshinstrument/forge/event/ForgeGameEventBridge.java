package com.cstav.genshinstrument.forge.event;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.event.ServerEvents;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Routes Forge's lifecycle events into common's handlers. Plumbing only - the
 * behavior lives in {@link ServerEvents}.
 */
@Mod.EventBusSubscriber(bus = Mod.EventBusSubscriber.Bus.FORGE, modid = GInstrumentMod.MODID)
public class ForgeGameEventBridge {

    /**
     * Fabric's equivalent is START_WORLD_TICK, which is server-side only and fires
     * before the tick - hence both guards.
     */
    @SubscribeEvent
    public static void onLevelTick(final TickEvent.LevelTickEvent event) {
        if ((event.phase != TickEvent.Phase.START) || event.level.isClientSide)
            return;

        ServerEvents.onServerTick(event.level);
    }

    @SubscribeEvent
    public static void onPlayerLeave(final PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            ServerEvents.onPlayerLeave(player);
    }

    /**
     * Stands in for Fabric's ServerEntityEvents.ENTITY_LOAD, which only fires
     * server-side.
     */
    @SubscribeEvent
    public static void onEntityJoinLevel(final EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide)
            return;

        ServerEvents.onEntityLoad(event.getEntity());
    }

}
