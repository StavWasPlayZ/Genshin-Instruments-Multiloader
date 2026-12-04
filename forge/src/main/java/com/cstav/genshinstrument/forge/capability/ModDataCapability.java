package com.cstav.genshinstrument.forge.capability;

import com.cstav.genshinstrument.GInstrumentMod;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Forge's backing for {@code IEntityDataHelper}: a capability holding one
 * CompoundTag per player.
 * <p>
 * The attachment id is the same {@code genshinstrument:instrument_caps} the previous
 * Forge build used, so existing saves keep deserializing into it.
 */
public class ModDataCapability {

    public static final Capability<ModData> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    public static final ResourceLocation ID = new ResourceLocation(GInstrumentMod.MODID, "instrument_caps");

    /** Holds the mod's persistent tag. */
    public record ModData(CompoundTag tag) {
        public ModData() {
            this(new CompoundTag());
        }
    }


    public static class Provider implements ICapabilitySerializable<CompoundTag> {

        private final ModData data = new ModData();
        private final LazyOptional<ModData> optional = LazyOptional.of(() -> data);

        @Override
        public <T> @NotNull LazyOptional<T> getCapability(final @NotNull Capability<T> cap, final @Nullable Direction side) {
            return CAPABILITY.orEmpty(cap, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.tag().copy();
        }

        @Override
        public void deserializeNBT(final CompoundTag nbt) {
            data.tag().merge(nbt);
        }

    }


    @Mod.EventBusSubscriber(modid = GInstrumentMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class Registration {
        @SubscribeEvent
        public static void onRegisterCapabilities(final RegisterCapabilitiesEvent event) {
            event.register(ModData.class);
        }
    }

    @Mod.EventBusSubscriber(modid = GInstrumentMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static class Attachment {

        @SubscribeEvent
        public static void onAttachCapabilities(final AttachCapabilitiesEvent<Entity> event) {
            if (event.getObject() instanceof Player)
                event.addCapability(ID, new Provider());
        }

        /**
         * Capabilities are not carried across death or dimension change on their own.
         */
        @SubscribeEvent
        public static void onPlayerClone(final PlayerEvent.Clone event) {
            event.getOriginal().reviveCaps();

            event.getOriginal().getCapability(CAPABILITY).ifPresent((original) ->
                event.getEntity().getCapability(CAPABILITY).ifPresent((clone) ->
                    clone.tag().merge(original.tag())
                )
            );

            event.getOriginal().invalidateCaps();
        }

    }

}
