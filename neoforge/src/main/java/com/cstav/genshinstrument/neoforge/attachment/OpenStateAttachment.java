package com.cstav.genshinstrument.neoforge.attachment;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.platform.services.IEntityDataHelper;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import com.cstav.genshinstrument.util.InstrumentOpenState;
import com.mojang.serialization.MapCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * NeoForge's backing for {@link IEntityDataHelper}: a player's {@link InstrumentOpenState}.
 * <p>
 * Keeps the id of the untyped CompoundTag attachment it replaces, {@link InstrumentEntityData#ATTACHMENT_ID},
 * and {@link InstrumentOpenState#CODEC} still reads that tag, so saves from before 5.2 carry over.
 * NeoForge saves attachments elsewhere than Forge saved capabilities, though,
 * so Forge-era data is not read back.
 */
public final class OpenStateAttachment {
    private OpenStateAttachment() {}

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
        DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, GInstrumentMod.MODID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<InstrumentOpenState>> OPEN_STATE =
        ATTACHMENT_TYPES.register(InstrumentEntityData.ATTACHMENT_ID.getPath(), () ->
            AttachmentType.builder(() -> InstrumentOpenState.CLOSED)
                // Stored as the record's map itself, as on 1.21.1
                .serialize(MapCodec.assumeMapUnsafe(InstrumentOpenState.CODEC))
                .build()
        );

    public static void register(final IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
    }

}
