package com.cstav.genshinstrument.criteria;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.networking.packet.instrument.c2s.C2SNotePacket;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * <p>The class holding the {@code genshinstrument:instrument_played} trigger.</p>
 * 
 * <p>
 * It is triggered in {@link C2SNotePacket} such that every sound
 * produced by an instrument will trigger this criteria.
 * It will pass the played instrument from within the {@code instrument} JSON item object.
 * </p>
 * 
 * Internally, used for triggering advancements for the player.
 */
public class InstrumentPlayedTrigger extends SimpleCriterionTrigger<InstrumentPlayedTrigger.TriggerInstance> {
    public static final ResourceLocation ID = GInstrumentMod.loc("instrument_played");


    @Override
    public @NotNull Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(final ServerPlayer player, final ItemStack instrument) {
        trigger(player, (triggerInstance) ->
            triggerInstance.matches(instrument)
        );
    }


    /**
     * @param instrument The instrument that must be played. Any instrument if empty.
     */
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType") // The shape SimpleInstance asks for
    public record TriggerInstance(Optional<ContextAwarePredicate> player, Optional<ItemPredicate> instrument)
            implements SimpleCriterionTrigger.SimpleInstance {

        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create((instance) -> instance.group(
            EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
            ItemPredicate.CODEC.optionalFieldOf("instrument").forGetter(TriggerInstance::instrument)
        ).apply(instance, TriggerInstance::new));

        public boolean matches(final ItemStack instrument) {
            return this.instrument.isEmpty() || this.instrument.get().test(instrument);
        }
    }

}
