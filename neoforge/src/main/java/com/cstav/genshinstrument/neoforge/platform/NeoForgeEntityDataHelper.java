package com.cstav.genshinstrument.neoforge.platform;

import com.cstav.genshinstrument.neoforge.attachment.ModDataAttachment;
import com.cstav.genshinstrument.platform.services.IEntityDataHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class NeoForgeEntityDataHelper implements IEntityDataHelper {

    @Override
    public CompoundTag getModTag(final Entity entity) {
        // Only players carry the data. An empty throwaway tag keeps callers from
        // having to null-check, without saving a tag on every entity asked about.
        return (entity instanceof Player)
            ? entity.getData(ModDataAttachment.MOD_DATA)
            : new CompoundTag();
    }

}
