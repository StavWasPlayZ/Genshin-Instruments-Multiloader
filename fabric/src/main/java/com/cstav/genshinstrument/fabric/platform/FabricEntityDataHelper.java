package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.fabric.attachment.OpenStateAttachment;
import com.cstav.genshinstrument.platform.services.IEntityDataHelper;
import com.cstav.genshinstrument.util.InstrumentOpenState;
import net.minecraft.world.entity.player.Player;

@SuppressWarnings("UnstableApiUsage")
public class FabricEntityDataHelper implements IEntityDataHelper {

    @Override
    public InstrumentOpenState getOpenState(final Player player) {
        final InstrumentOpenState state = player.getAttached(OpenStateAttachment.OPEN_STATE);
        return (state == null) ? InstrumentOpenState.CLOSED : state;
    }

    @Override
    public void setOpenState(final Player player, final InstrumentOpenState state) {
        player.setAttached(OpenStateAttachment.OPEN_STATE, state.isOpen() ? state : null);
    }

}
