package com.cstav.genshinstrument;

import com.cstav.genshinstrument.item.GIItems;
import com.cstav.genshinstrument.platform.Services;
import dev.architectury.registry.CreativeTabRegistry;
import dev.architectury.registry.registries.DeferredRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Supplier;

/**
 * A class holding and managing creative mode tabs for the
 * Genshin Instruments mod
 */
public final class GICreativeModeTabs {
    private GICreativeModeTabs() {}

    public static void load() {
        TABS.register();
    }

    /**
     * A priority-based map for mapping item placements in tabs.
     * Tab -> priority -> item.
     */
    private static final HashMap<ResourceKey<CreativeModeTab>, TreeMap<Integer, List<Entry>>> TAB_MAP = new HashMap<>();

    /**
     * A queued tab addition. Items are held as suppliers because NeoForge does not
     * create registry objects until its registry event, which runs after this
     * queueing happens.
     *
     * @param appearsBefore may be null
     */
    private record Entry(Supplier<Item> item, Supplier<Item> appearsBefore) {}

    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(GInstrumentMod.MODID, Registries.CREATIVE_MODE_TAB);

    /**
     * You are encouraged to add to this tab via {@link GICreativeModeTabs#addToInstrumentsTab}.
     * Addon tabs may use its key to be ordered after it.
     */
    public static final ResourceKey<CreativeModeTab> INSTRUMENTS_TAB = register("instruments_tab", () ->
        CreativeTabRegistry.create(
            Component.translatable("genshinstrument.itemGroup.instruments"),
            () -> new ItemStack(GIItems.FLORAL_ZITHER.get())
        )
    );

    /**
     * Registers a tab of this mod's own, returning its key.
     * <p>
     * The key is derived rather than read back from the registry, since on NeoForge the
     * tab itself does not exist until the registry event runs.
     */
    private static ResourceKey<CreativeModeTab> register(final String name, final Supplier<CreativeModeTab> tab) {
        TABS.register(name, tab);

        return ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            GInstrumentMod.loc(name)
        );
    }


    //#region Item registration

    /**
     * @return A unique priority number for your mod
     */
    public static int getUniquePriority(final String modId) {
        return modId.hashCode() + 2;
    }

    // Instrument tab

    /**
     * Queues the item to the registration event of the Instruments tab
     * @param priority The priority sort of this item. 0 is designated to the GI mod, 1 to EMI.
     * @param item The desired item
     */
    public static void addToInstrumentsTab(int priority, Item item) {
        addToInstrumentsTab(priority, item, null);
    }
    /**
     * Queues the item to the registration event of the Instruments tab
     * @param priority The priority sort of this item. 0 is designated to the GI mod, 1 to EMI.
     * @param item A supplier of the desired item. Prefer this overload for items that
     *             are still being registered, as NeoForge fills registry objects late.
     */
    public static void addToInstrumentsTab(int priority, Supplier<Item> item) {
        addToInstrumentsTab(priority, item, null);
    }
    /**
     * Queues the item to the registration event of the Instruments tab
     * @param priority The priority sort of this item. 0 is designated to the GI mod, 1 to EMI.
     * @param item A supplier of the desired item
     * @param appearsBefore This item should appear before the given item
     */
    public static void addToInstrumentsTab(int priority, Supplier<Item> item, Supplier<Item> appearsBefore) {
        addToTab(priority, INSTRUMENTS_TAB, item, appearsBefore);
    }
    /**
     * Queues the item to the registration event of the Instruments tab
     * @param priority The priority sort of this item. 0 is designated to the GI mod, 1 to EMI.
     * @param item The desired item
     * @param appearsBefore This item should appear before the given item
     */
    public static void addToInstrumentsTab(int priority, Item item, Item appearsBefore) {
        addToTab(priority, INSTRUMENTS_TAB, item, appearsBefore);
    }

    // Creative mode tab

    /**
     * Queues the item to the registration event of the given tab
     * @param priority The priority sort of this item. 0 is designated to the GI mod, 1 to EMI.
     * @param tab The desired tab
     * @param item The desired item
     */
    private static void addToTab(int priority, CreativeModeTab tab, Item item) {
        addToTab(priority, tab, item, null);
    }
    /**
     * Queues the item to the registration event of the given tab
     * @param priority The priority sort of this item. 0 is designated to the GI mod, 1 to EMI.
     * @param tab The desired tab
     * @param item The desired item
     * @param appearsBefore This item should appear before the given item
     */
    private static void addToTab(int priority, CreativeModeTab tab, Item item, Item appearsBefore) {
        addToTab(priority, BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).orElseThrow(), item, appearsBefore);
    }

    // Registry key tab

    /**
     * Queues the item to the registration event of the given tab
     * @param priority The priority sort of this item. 0 is designated to the GI mod, 1 to EMI.
     * @param tab The desired tab
     * @param item The desired item
     */
    public static void addToTab(int priority, ResourceKey<CreativeModeTab> tab, Item item) {
        addToTab(priority, tab, item, null);
    }
    /**
     * Queues the item to the registration event of the given tab
     * @param priority The priority sort of this item. 0 is designated to the GI mod, 1 to EMI.
     * @param tab The desired tab
     * @param item The desired item
     */
    public static void addToTab(int priority, ResourceKey<CreativeModeTab> tab, Item item, Item appearsBefore) {
        addToTab(priority, tab, () -> item, (appearsBefore == null) ? null : () -> appearsBefore);
    }

    /**
     * Queues the item to the registration event of the given tab
     * @param priority The priority sort of this item. 0 is designated to the GI mod, 1 to EMI.
     * @param tab The desired tab
     * @param item A supplier of the desired item
     */
    public static void addToTab(int priority, ResourceKey<CreativeModeTab> tab, Supplier<Item> item) {
        addToTab(priority, tab, item, null);
    }
    /**
     * Queues the item to the registration event of the given tab
     * @param priority The priority sort of this item. 0 is designated to the GI mod, 1 to EMI.
     * @param tab The desired tab
     * @param item A supplier of the desired item
     * @param appearsBefore This item should appear before the given item. May be null.
     * @implNote Synchronized because NeoForge constructs mods in parallel, and plugin mods queue their items from
     * their own construction.
     */
    public static synchronized void addToTab(int priority, ResourceKey<CreativeModeTab> tab, Supplier<Item> item, Supplier<Item> appearsBefore) {
        if (!TAB_MAP.containsKey(tab)) {
            Services.creativeTabs().appendToTab(tab, () -> stacksOf(tab));
            TAB_MAP.put(tab, new TreeMap<>());
        }

        TAB_MAP.get(tab)
            .computeIfAbsent(priority, (p) -> new ArrayList<>())
            .add(new Entry(item, appearsBefore));
    }

    /**
     * The stacks the given tab gets, by priority, each priority bucket {@link #resolve resolved}.
     */
    private static synchronized List<ItemStack> stacksOf(final ResourceKey<CreativeModeTab> tab) {
        final List<ItemStack> stacks = new ArrayList<>();

        for (final List<Entry> entries : TAB_MAP.get(tab).values()) {
            for (final Item item : resolve(entries)) {
                stacks.add(new ItemStack(item));
            }
        }

        return stacks;
    }

    /**
     * Resolves a priority bucket into the item order it should contribute to the tab.
     * <p>
     * The appearsBefore pass runs here rather than at queueing time because the items
     * only exist once registration has run.
     */
    private static List<Item> resolve(final List<Entry> entries) {
        final List<Item> items = new ArrayList<>(entries.size());

        for (final Entry entry : entries) {
            final Item item = entry.item().get();

            final int index = (entry.appearsBefore() == null)
                ? -1
                : items.indexOf(entry.appearsBefore().get());

            if (index == -1) {
                items.add(item);
            } else {
                items.add(index, item);
            }
        }

        return items;
    }

    //#endregion

}
