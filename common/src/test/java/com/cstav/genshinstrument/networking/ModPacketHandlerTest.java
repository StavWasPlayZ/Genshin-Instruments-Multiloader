package com.cstav.genshinstrument.networking;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ModPacketHandlerTest {

    private static class ToClientPacket implements IModPacket {
        @Override
        public void handle(Player player) {}
    }
    private static class ToServerPacket implements IModPacket {
        @Override
        public void handle(Player player) {}
    }
    private static class StrayPacket implements IModPacket {
        @Override
        public void handle(Player player) {}
    }

    private final ModPacketHandler handler = new ModPacketHandler("some_addon",
        List.of(ToClientPacket.class), List.of(ToServerPacket.class)
    );

    @Test
    void idsLiveUnderTheHandlersNamespace() {
        assertEquals(ResourceLocation.fromNamespaceAndPath("some_addon", "toclientpacket"), handler.id(ToClientPacket.class));
        assertEquals(ResourceLocation.fromNamespaceAndPath("some_addon", "toserverpacket"), handler.id(ToServerPacket.class));
    }

    @Test
    void rejectsPacketsOfOtherHandlers() {
        assertThrows(IllegalArgumentException.class, () -> handler.id(StrayPacket.class));
    }
}
