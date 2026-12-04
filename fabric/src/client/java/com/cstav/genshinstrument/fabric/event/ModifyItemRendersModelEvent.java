package com.cstav.genshinstrument.fabric.event;

import dev.architectury.event.Event;
import dev.architectury.event.EventFactory;
import dev.architectury.event.EventResult;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.renderer.ItemModelShaper;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Fired when an item is about to be rendered, allowing listeners to swap the model it renders with.
 */
@Environment(EnvType.CLIENT)
@FunctionalInterface
public interface ModifyItemRendersModelEvent {
    Event<ModifyItemRendersModelEvent> EVENT = EventFactory.createEventResult();

    /**
     * @return {@link EventResult#interruptFalse()} after {@link ModifyItemRendersModelEventArgs#setModel
     * replacing the model}, to stop later replacements; otherwise {@link EventResult#pass()}
     */
    @SuppressWarnings("UnusedReturnValue") // Read by Architectury to stop later listeners
    EventResult onModifyItemRendersModel(ModifyItemRendersModelEventArgs args);

    class ModifyItemRendersModelEventArgs {
        private BakedModel model;
        public final ItemStack itemStack;
        public final ItemDisplayContext context;
        public final ItemModelShaper itemModelShaper;

        public ModifyItemRendersModelEventArgs(BakedModel model,
                                               ItemStack stack,
                                               ItemDisplayContext context,
                                               ItemModelShaper itemModelShaper) {
            this.model = model;
            this.itemStack = stack;
            this.context = context;
            this.itemModelShaper = itemModelShaper;
        }

        public BakedModel getModel() {
            return model;
        }

        /**
         * Replaces the model with the given model.
         * @param model The model to replace
         */
        public void setModel(BakedModel model) {
            this.model = model;
        }
    }
}
