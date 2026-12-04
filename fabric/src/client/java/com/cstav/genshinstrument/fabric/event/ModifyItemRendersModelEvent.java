package com.cstav.genshinstrument.fabric.event;

import com.cstav.genshinstrument.event.impl.Cancelable;
import com.cstav.genshinstrument.event.impl.Event;
import com.cstav.genshinstrument.event.impl.EventArgs;
import com.cstav.genshinstrument.event.impl.EventFactory;
import com.cstav.genshinstrument.event.impl.ModEvent;
import com.cstav.genshinstrument.fabric.event.ModifyItemRendersModelEvent.ModifyItemRendersModelEventArgs;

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
public interface ModifyItemRendersModelEvent extends ModEvent<ModifyItemRendersModelEventArgs> {
    Event<ModifyItemRendersModelEvent> EVENT = EventFactory.createArrayBacked(ModifyItemRendersModelEvent.class,
        (listeners) -> args -> ModEvent.handleEvent(listeners, args)
    );

    @Cancelable
    class ModifyItemRendersModelEventArgs extends EventArgs {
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
         * Replaces the model with the given model
         * and cancels this event (and any future replacements).
         * @param model The model to replace
         */
        public void setModel(BakedModel model) {
            this.model = model;
            cancel();
        }
    }
}
