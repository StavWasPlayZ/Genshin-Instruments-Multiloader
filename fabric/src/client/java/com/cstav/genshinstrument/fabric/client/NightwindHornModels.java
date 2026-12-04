package com.cstav.genshinstrument.fabric.client;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.fabric.event.ModifyItemRendersModelEvent;
import com.cstav.genshinstrument.fabric.event.ModifyItemRendersModelEvent.ModifyItemRendersModelEventArgs;
import com.cstav.genshinstrument.item.GIItems;

import dev.architectury.event.EventResult;

import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the Nightwind Horn as its flat item model in the GUI, on the ground and in item frames.
 * <p>
 * Fabric has no data-driven equivalent on 1.20.1, so the swap is done here.
 */
public final class NightwindHornModels {
    private NightwindHornModels() {}

    private static final ResourceLocation FLAT_MODEL =
        new ResourceLocation(GInstrumentMod.MODID, "item/nightwind_horn_item");

    public static void register() {
        ModelLoadingPlugin.register((context) -> context.addModels(FLAT_MODEL));
        ModifyItemRendersModelEvent.EVENT.register(NightwindHornModels::onItemRenders);
    }

    private static EventResult onItemRenders(final ModifyItemRendersModelEventArgs args) {
        if (!args.itemStack.is(GIItems.NIGHTWIND_HORN.get()))
            return EventResult.pass();

        switch (args.context) {
            case GUI, GROUND, FIXED -> {
                args.setModel(args.itemModelShaper.getModelManager().getModel(FLAT_MODEL));
                return EventResult.interruptFalse();
            }
            default -> {
                return EventResult.pass();
            }
        }
    }

}
