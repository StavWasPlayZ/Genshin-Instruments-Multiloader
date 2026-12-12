package com.cstav.genshinstrument.platform.services;

import dev.architectury.registry.CreativeTabRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.Supplier;

/**
 * Adds items to the end of a creative mode tab, including tabs of vanilla and other mods.
 * <p>
 * Architectury's {@link CreativeTabRegistry#modify} output appends by inserting after
 * {@link ItemStack#EMPTY}, which NeoForge rejects because the empty stack is never in a
 * tab. Fabric's and NeoForge's own tab events both append directly, so this seam uses them.
 *
 * @author StavWasPlayZ
 */
@SuppressWarnings("UnstableApiUsage")
public interface ICreativeTabHelper {

    /**
     * Appends the supplied stacks, in order, to the given tab every time its contents are built.
     * The supplier is asked anew on every build, so it may resolve registry objects lazily.
     */
    void appendToTab(ResourceKey<CreativeModeTab> tab, Supplier<List<ItemStack>> stacks);

}
