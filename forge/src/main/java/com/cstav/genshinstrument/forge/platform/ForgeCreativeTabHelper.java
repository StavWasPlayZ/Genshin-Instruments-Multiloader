package com.cstav.genshinstrument.forge.platform;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.platform.services.ICreativeTabHelper;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class ForgeCreativeTabHelper implements ICreativeTabHelper {

    /**
     * Forge delivers tab contents through a single event covering every tab, so
     * contributors are collected per tab and dispatched by the bridge below.
     */
    private static final Map<ResourceKey<CreativeModeTab>, List<Consumer<Consumer<Item>>>> CONTRIBUTORS = new HashMap<>();

    @Override
    public CreativeModeTab.Builder tabBuilder() {
        // Forge patches in this no-argument form; vanilla only has builder(row, column).
        return CreativeModeTab.builder();
    }

    @Override
    public void addTabContents(final ResourceKey<CreativeModeTab> tab, final Consumer<Consumer<Item>> contributor) {
        CONTRIBUTORS.computeIfAbsent(tab, (t) -> new ArrayList<>()).add(contributor);
    }


    @Mod.EventBusSubscriber(modid = GInstrumentMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Bridge {

        @SubscribeEvent
        public static void onBuildContents(final BuildCreativeModeTabContentsEvent event) {
            final List<Consumer<Consumer<Item>>> contributors = CONTRIBUTORS.get(event.getTabKey());
            if (contributors == null)
                return;

            contributors.forEach((contributor) -> contributor.accept(event::accept));
        }

    }

}
