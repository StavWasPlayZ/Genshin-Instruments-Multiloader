package com.cstav.genshinstrument.platform.services;

import com.cstav.genshinstrument.util.InstrumentEntityData;
import com.cstav.genshinstrument.util.InstrumentOpenState;
import net.minecraft.world.entity.player.Player;

/**
 * Per-player mod data: where each loader keeps a player's {@link InstrumentOpenState}.
 * <p>
 * Both back it with a player attachment, id {@link InstrumentEntityData#ATTACHMENT_ID},
 * saved with {@link InstrumentOpenState#CODEC}. Nothing is stored while closed.
 *
 * @author StavWasPlayZ
 */
public interface IEntityDataHelper {

    InstrumentOpenState getOpenState(Player player);

    /**
     * Stores the state, or removes it when {@link InstrumentOpenState#CLOSED closed}.
     */
    void setOpenState(Player player, InstrumentOpenState state);

}
