package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.platform.services.ICreativeTabHelper;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

import java.util.function.Consumer;

public class FabricCreativeTabHelper implements ICreativeTabHelper {

    @Override
    public CreativeModeTab.Builder tabBuilder() {
        return FabricItemGroup.builder();
    }

    @Override
    public void addTabContents(final ResourceKey<CreativeModeTab> tab, final Consumer<Consumer<Item>> contributor) {
        ItemGroupEvents.modifyEntriesEvent(tab).register((content) ->
            contributor.accept(content::accept)
        );
    }

}
