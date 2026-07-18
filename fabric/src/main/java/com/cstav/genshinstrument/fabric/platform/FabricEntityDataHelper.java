package com.cstav.genshinstrument.fabric.platform;

import com.cstav.genshinstrument.mixin.util.IEntityModData;
import com.cstav.genshinstrument.platform.services.IEntityDataHelper;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

public class FabricEntityDataHelper implements IEntityDataHelper {

    @Override
    public CompoundTag getModTag(final Entity entity) {
        // Implemented on Entity by the EntityNBTInjector mixin.
        return ((IEntityModData) entity).genshinstrument$getPersistentData();
    }

}
