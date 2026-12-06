package com.cstav.genshinstrument.platform.services;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

/**
 * Persistent per-entity mod data.
 * <p>
 * The seam is deliberately just the tag: everything this mod stores about an entity
 * is plain NBT, so only <i>getting somewhere to put it</i> is loader-specific. Fabric
 * backs it with an entity mixin, NeoForge with an attachment, and the interpretation of
 * the tag stays in common with {@code InstrumentEntityData}.
 *
 * @author StavWasPlayZ
 */
public interface IEntityDataHelper {

    /**
     * This mod's persistent data tag for the given entity. Mutating the returned tag
     * is what persists - there is no separate write call.
     */
    CompoundTag getModTag(Entity entity);

}
