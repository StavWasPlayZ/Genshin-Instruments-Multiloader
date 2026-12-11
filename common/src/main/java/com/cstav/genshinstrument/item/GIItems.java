package com.cstav.genshinstrument.item;

import com.cstav.genshinstrument.GICreativeModeTabs;
import com.cstav.genshinstrument.GInstrumentMod;
import dev.architectury.registry.registries.DeferredRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;

import java.util.function.Function;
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


    private static Supplier<Item> register(final String id, final Function<Item.Properties, Item> item) {
        final ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, loc(id));
        final Supplier<Item> registered = ITEMS.register(id, () -> item.apply(new Item.Properties().setId(key)));
        addToItemGroups(registered);

        return registered;
    }


    private static void addToItemGroups(final Supplier<Item> item) {
        // All shall go to the instruments and tools tab
        GICreativeModeTabs.addToInstrumentsTab(0, item);
        GICreativeModeTabs.addToTab(0, CreativeModeTabs.TOOLS_AND_UTILITIES, item);
    }


    private static Identifier loc(final String path) {
        return GInstrumentMod.loc(path);
    }


    public static void load() {
        ITEMS.register();
        GInstrumentMod.LOGGER.info("Registered all instrument items");
    }

}
