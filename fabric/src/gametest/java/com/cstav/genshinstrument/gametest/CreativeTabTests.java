package com.cstav.genshinstrument.gametest;

import com.cstav.genshinstrument.GICreativeModeTabs;
import com.cstav.genshinstrument.item.GIItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/**
 * Builds the creative tabs GI adds to and checks their contents. Runs on Fabric only, but goes through
 * {@link GICreativeModeTabs}' ordering, which both loaders share.
 */
@SuppressWarnings("unused")
public class CreativeTabTests implements FabricGameTest {

    /** Every GI instrument, in the order it is registered and shown */
    private static final List<Supplier<Item>> INSTRUMENTS = List.of(
        GIItems.WINDSONG_LYRE,
        GIItems.VINTAGE_LYRE,
        GIItems.FLORAL_ZITHER,
        GIItems.GLORIOUS_DRUM,
        GIItems.NIGHTWIND_HORN,
        GIItems.UKULELE,
        GIItems.DJEM_DJEM_DRUM
    );


    private static void check(final boolean condition, final String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static List<Item> build(final GameTestHelper helper, final ResourceKey<CreativeModeTab> key) {
        final CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(key);
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(
            helper.getLevel().enabledFeatures(), false, helper.getLevel().registryAccess()
        ));

        return tab.getDisplayItems().stream().map(ItemStack::getItem).toList();
    }

    private static List<Item> instruments() {
        return INSTRUMENTS.stream().map(Supplier::get).toList();
    }


    @GameTest(template = EMPTY_STRUCTURE)
    public void instrumentsTabHoldsEveryInstrumentInOrder(final GameTestHelper helper) {
        final List<Item> items = build(helper, GICreativeModeTabs.INSTRUMENTS_TAB);
        check(items.equals(instruments()), "Instruments tab holds " + items);

        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void toolsTabEndsWithEveryInstrumentInOrder(final GameTestHelper helper) {
        final List<Item> items = build(helper, CreativeModeTabs.TOOLS_AND_UTILITIES);
        final List<Item> expected = instruments();

        check(items.size() > expected.size(), "Tools & Utilities holds only " + items);
        check(items.subList(items.size() - expected.size(), items.size()).equals(expected),
            "Tools & Utilities does not end with the instruments: " + items);

        helper.succeed();
    }

}
