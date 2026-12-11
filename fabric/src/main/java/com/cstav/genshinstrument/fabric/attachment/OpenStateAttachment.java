package com.cstav.genshinstrument.fabric.attachment;

import com.cstav.genshinstrument.platform.services.IEntityDataHelper;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import com.cstav.genshinstrument.util.InstrumentOpenState;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/**
 * Fabric's backing for {@link IEntityDataHelper}: a player's {@link InstrumentOpenState}.
 * <p>
 * Data from before 5.2, kept under the entity's {@code genshinstrument:instrument_caps} NBT key,
 * is not read back. It only ever held a closed state, unless the server crashed with an instrument
 * open, and it is dropped on the next save.
 */
@SuppressWarnings("UnstableApiUsage")
public final class OpenStateAttachment {
    private OpenStateAttachment() {}

    public static final AttachmentType<InstrumentOpenState> OPEN_STATE =
        AttachmentRegistry.createPersistent(InstrumentEntityData.ATTACHMENT_ID, InstrumentOpenState.CODEC);

    /**
     * Registers {@link #OPEN_STATE}, by loading this class.
     */
    public static void register() {}

}
