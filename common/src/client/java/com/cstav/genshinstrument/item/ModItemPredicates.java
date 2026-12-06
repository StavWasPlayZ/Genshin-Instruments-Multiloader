package com.cstav.genshinstrument.item;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import com.mojang.serialization.MapCodec;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * GI's item model properties, used by the item model definitions in {@code assets/<namespace>/items}.
 * Each loader module registers them under their ids.
 */
@Environment(EnvType.CLIENT)
public final class ModItemPredicates {
    private ModItemPredicates() {}

    /**
     * The id of {@link InstrumentOpen}, a {@code minecraft:condition} property
     */
    public static final Identifier INSTRUMENT_OPEN = GInstrumentMod.loc("instrument_open");

    /**
     * Whether the item is the instrument its holder currently has open
     */
    public record InstrumentOpen() implements ConditionalItemModelProperty {
        public static final MapCodec<InstrumentOpen> MAP_CODEC = MapCodec.unit(new InstrumentOpen());

        @Override
        public boolean get(@NotNull ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity entity,
                           int seed, @NotNull ItemDisplayContext displayContext) {
            return isInstrumentOpen(stack, entity);
        }

        @Override
        public @NotNull MapCodec<InstrumentOpen> type() {
            return MAP_CODEC;
        }
    }

    /**
     * Derives the {@link InstrumentEntityData} open state as an item model property
     */
    public static boolean isInstrumentOpen(final ItemStack stack, final @Nullable LivingEntity entity) {
        if (!(entity instanceof Player player))
            return false;

        if (!InstrumentEntityData.isOpen(player) || !InstrumentEntityData.isItem(player))
            return false;

        return ItemStack.matches(stack, player.getItemInHand(InstrumentEntityData.getHand(player)));
    }

}
