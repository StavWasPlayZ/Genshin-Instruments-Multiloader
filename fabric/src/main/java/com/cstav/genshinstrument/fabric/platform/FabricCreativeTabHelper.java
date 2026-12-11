package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.platform.services.ICreativeTabHelper;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

public class FabricCreativeTabHelper implements ICreativeTabHelper {

    @Override
    public void appendToTab(final ResourceKey<CreativeModeTab> tab, final Supplier<List<ItemStack>> stacks) {
        CreativeModeTabEvents.modifyOutputEvent(tab).register((output) ->
            stacks.get().forEach(output::accept)
        );
    }

}
