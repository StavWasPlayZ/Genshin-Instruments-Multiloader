package com.cstav.genshinstrument.criteria;


import com.cstav.genshinstrument.event.InstrumentPlayedEvent;

import dev.architectury.event.EventResult;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ModCriteria {

    public static final InstrumentPlayedTrigger INSTRUMENT_PLAYED_TRIGGER = CriteriaTriggers.register(new InstrumentPlayedTrigger());

    @SuppressWarnings("resource")
    public static void register() {
        InstrumentPlayedEvent.EVENT.register((args) -> {
            if (args.level().isClientSide)
                return EventResult.pass();
            // Only get player events
            if (!args.isByPlayer())
                return EventResult.pass();

            final Item instrument = BuiltInRegistries.ITEM.get(args.soundMeta().instrumentId());
            // Perhaps troll packets
            if (instrument == Items.AIR)
                return EventResult.pass();

            //noinspection OptionalGetWithoutIsPresent
            INSTRUMENT_PLAYED_TRIGGER.trigger(
                (ServerPlayer) args.entityInfo().get().entity,
                new ItemStack(instrument)
            );
            return EventResult.pass();
        });
    }
    
}