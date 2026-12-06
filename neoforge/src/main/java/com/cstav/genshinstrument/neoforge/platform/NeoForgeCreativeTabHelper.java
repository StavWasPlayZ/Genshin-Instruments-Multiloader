package com.cstav.genshinstrument.neoforge.platform;

import com.cstav.genshinstrument.platform.services.ICreativeTabHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public class NeoForgeCreativeTabHelper implements ICreativeTabHelper {

    /** Tab -> its appenders, in the order they were added */
    private static final Map<ResourceKey<CreativeModeTab>, List<Supplier<List<ItemStack>>>> APPENDERS = new HashMap<>();

    @Override
    public void appendToTab(final ResourceKey<CreativeModeTab> tab, final Supplier<List<ItemStack>> stacks) {
        synchronized (APPENDERS) {
            APPENDERS.computeIfAbsent(tab, (key) -> new ArrayList<>()).add(stacks);
        }
    }

    /**
     * Registered on the mod bus by the NeoForge entrypoint.
     */
    public static void onBuildContents(final BuildCreativeModeTabContentsEvent event) {
        final List<Supplier<List<ItemStack>>> appenders;
        synchronized (APPENDERS) {
            appenders = List.copyOf(APPENDERS.getOrDefault(event.getTabKey(), List.of()));
        }

        appenders.forEach((stacks) -> stacks.get().forEach(event::accept));
    }

}
