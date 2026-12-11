package com.cstav.genshinstrument.fabric.attachment;

import com.cstav.genshinstrument.platform.services.IEntityDataHelper;
import com.cstav.genshinstrument.util.InstrumentEntityData;
import com.cstav.genshinstrument.util.InstrumentOpenState;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/**
 * Fabric's backing for {@link IEntityDataHelper}: a player's {@link InstrumentOpenState}.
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
