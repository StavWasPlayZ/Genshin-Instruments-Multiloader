package com.cstav.genshinstrument.forge.platform;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Client-only accessor, kept separate so that a dedicated server never
 * class-loads {@link Minecraft}.
 */
@OnlyIn(Dist.CLIENT)
class ForgeClientNetworking {

    static Player localPlayer() {
        return Minecraft.getInstance().player;
    }

}
