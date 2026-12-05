package com.cstav.genshinstrument.neoforge.attachment;

import com.cstav.genshinstrument.GInstrumentMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * NeoForge's backing for {@code IEntityDataHelper}: an attachment holding one
 * CompoundTag per player.
 * <p>
 * Keeps the id of the Forge capability it replaces, {@code genshinstrument:instrument_caps}.
 * NeoForge saves attachments elsewhere than Forge saved capabilities, though,
 * so Forge-era data is not read back.
 */
public final class ModDataAttachment {
    private ModDataAttachment() {}

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
        DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, GInstrumentMod.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CompoundTag>> MOD_DATA =
        ATTACHMENT_TYPES.register("instrument_caps", () ->
            AttachmentType.builder(() -> new CompoundTag())
                // Stored as the tag itself, as on 1.21.1
                .serialize(MapCodec.assumeMapUnsafe(CompoundTag.CODEC))
                .build()
        );

    public static void register(final IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
    }

}
