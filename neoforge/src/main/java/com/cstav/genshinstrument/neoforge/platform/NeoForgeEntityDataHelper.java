package com.cstav.genshinstrument.neoforge.platform;

import com.cstav.genshinstrument.neoforge.attachment.OpenStateAttachment;
import com.cstav.genshinstrument.platform.services.IEntityDataHelper;
import com.cstav.genshinstrument.util.InstrumentOpenState;
import net.minecraft.world.entity.player.Player;

public class NeoForgeEntityDataHelper implements IEntityDataHelper {

    @Override
    public InstrumentOpenState getOpenState(final Player player) {
        return player.getExistingData(OpenStateAttachment.OPEN_STATE).orElse(InstrumentOpenState.CLOSED);
    }

    @Override
    public void setOpenState(final Player player, final InstrumentOpenState state) {
        if (state.isOpen()) {
            player.setData(OpenStateAttachment.OPEN_STATE, state);
        } else {
            player.removeData(OpenStateAttachment.OPEN_STATE);
        }
    }

}
