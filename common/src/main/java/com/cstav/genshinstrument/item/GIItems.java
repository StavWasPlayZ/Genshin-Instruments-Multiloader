package com.cstav.genshinstrument.item;

import com.cstav.genshinstrument.GICreativeModeTabs;
import com.cstav.genshinstrument.GInstrumentMod;
import dev.architectury.registry.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

public class GIItems {

    private static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(GInstrumentMod.MODID, Registries.ITEM);

    public static final Supplier<Item>
        WINDSONG_LYRE = register("windsong_lyre", InstrumentItem::new),
        VINTAGE_LYRE = register("vintage_lyre", InstrumentItem::new),
        FLORAL_ZITHER = register("floral_zither", InstrumentItem::new),
        GLORIOUS_DRUM = register("glorious_drum", InstrumentItem::new),

        NIGHTWIND_HORN = register("nightwind_horn", NightwindHornItem::new),

        UKULELE = register("ukulele", InstrumentItem::new),

        DJEM_DJEM_DRUM = register("djem_djem_drum", InstrumentItem::new)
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


    public static void load() {
        ITEMS.register();
        GInstrumentMod.LOGGER.info("Registered all instrument items");
    }

}
