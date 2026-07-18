package com.cstav.genshinstrument.platform.services;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import java.util.function.Consumer;

/**
 * Creative mode tab creation and population.
 *
 * @author StavWasPlayZ
 */
public interface ICreativeTabHelper {

    /**
     * A builder for a new tab of this mod's own.
     * <p>
     * Vanilla only exposes a builder taking an explicit row and column; both loaders
     * add a no-argument form that appends the tab appropriately, and they are
     * different methods, hence this seam.
     */
    CreativeModeTab.Builder tabBuilder();

    /**
     * Registers a contributor of entries to the given tab.
     * <p>
     * The contributor is handed an acceptor to feed items to, and is invoked whenever
     * the loader builds that tab's contents - which is after registration has run,
     * so item suppliers are safe to resolve by then.
     */
    void addTabContents(ResourceKey<CreativeModeTab> tab, Consumer<Consumer<Item>> contributor);

}
