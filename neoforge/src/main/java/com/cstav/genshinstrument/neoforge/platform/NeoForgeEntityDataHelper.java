package com.cstav.genshinstrument.forge.platform;

import com.cstav.genshinstrument.platform.services.IEntityDataHelper;
import com.cstav.genshinstrument.forge.capability.ModDataCapability;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public class ForgeEntityDataHelper implements IEntityDataHelper {

    @Override
    public CompoundTag getModTag(final Entity entity) {
        return entity.getCapability(ModDataCapability.CAPABILITY)
            .map(ModDataCapability.ModData::tag)
            // Entities we never attached to (non-players) have no capability. An empty
            // throwaway tag keeps callers from having to null-check.
            .orElseGet(CompoundTag::new);
    }

}
