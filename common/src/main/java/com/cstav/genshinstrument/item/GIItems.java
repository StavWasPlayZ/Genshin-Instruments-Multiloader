package com.cstav.genshinstrument.item;

import com.cstav.genshinstrument.GICreativeModeTabs;
import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.platform.Services;
import com.cstav.genshinstrument.platform.registry.RegistrationProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

import static com.cstav.genshinstrument.networking.packet.instrument.util.InstrumentPacketUtil.sendOpenPacket;

public class GIItems {

    private static final RegistrationProvider<Item> ITEMS =
        Services.registry().provider(Registries.ITEM, GInstrumentMod.MODID);

    public static final Supplier<Item>
        WINDSONG_LYRE = register("windsong_lyre", () ->
            new InstrumentItem(
                (player) -> sendOpenPacket(player, loc("windsong_lyre"))
            )
        ),
        VINTAGE_LYRE = register("vintage_lyre", () ->
            new InstrumentItem(
                (player) -> sendOpenPacket(player, loc("vintage_lyre"))
            )
        ),
        FLORAL_ZITHER = register("floral_zither", () ->
            new InstrumentItem(
                (player) -> sendOpenPacket(player, loc("floral_zither"))
            )
        ),
        GLORIOUS_DRUM = register("glorious_drum", () ->
            new InstrumentItem(
                (player) -> sendOpenPacket(player, loc("glorious_drum"))
            )
        ),

        NIGHTWIND_HORN = register("nightwind_horn", () ->
            new NightwindHornItem(
                (player) -> sendOpenPacket(player, loc("nightwind_horn"))
            )
        ),

        UKULELE = register("ukulele", () ->
            new InstrumentItem(
                (player) -> sendOpenPacket(player, loc("ukulele"))
            )
        ),

        DJEM_DJEM_DRUM = register("djem_djem_drum", () ->
            new InstrumentItem(
                (player) -> sendOpenPacket(player, loc("djem_djem_drum"))
            )
        )
    ;


    private static Supplier<Item> register(final String id, final Supplier<Item> item) {
        final Supplier<Item> registered = ITEMS.register(id, item);
        addToItemGroups(registered);

        return registered;
    }


    private static void addToItemGroups(final Supplier<Item> item) {
        // All shall go to the instruments and tools tab
        GICreativeModeTabs.addToInstrumentsTab(0, item);
        GICreativeModeTabs.addToTab(0, CreativeModeTabs.TOOLS_AND_UTILITIES, item);
    }


    private static ResourceLocation loc(final String path) {
        return new ResourceLocation(GInstrumentMod.MODID, path);
    }


    public static void load() {
        GInstrumentMod.LOGGER.info("Registered all instrument items");
    }

}
