package com.cstav.genshinstrument.criteria;


import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.event.InstrumentPlayedEvent;

import dev.architectury.event.EventResult;
import dev.architectury.registry.registries.DeferredRegister;
import dev.architectury.registry.registries.RegistrySupplier;
import net.minecraft.advancements.triggers.CriterionTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ModCriteria {

    private static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
        DeferredRegister.create(GInstrumentMod.MODID, Registries.TRIGGER_TYPE);

    public static final RegistrySupplier<InstrumentPlayedTrigger> INSTRUMENT_PLAYED_TRIGGER =
        TRIGGERS.register(InstrumentPlayedTrigger.ID, InstrumentPlayedTrigger::new);

    @SuppressWarnings("resource")
    public static void register() {
        TRIGGERS.register();

        InstrumentPlayedEvent.EVENT.register((args) -> {
            if (args.level().isClientSide())
                return EventResult.pass();
            // Only get player events
            if (!args.isByPlayer())
                return EventResult.pass();

            final Item instrument = BuiltInRegistries.ITEM.getValue(args.soundMeta().instrumentId());
            // Perhaps troll packets
            if (instrument == Items.AIR)
                return EventResult.pass();

            //noinspection OptionalGetWithoutIsPresent
            INSTRUMENT_PLAYED_TRIGGER.get().trigger(
                (ServerPlayer) args.entityInfo().get().entity,
                new ItemStack(instrument)
            );
            return EventResult.pass();
        });
    }
    
}
