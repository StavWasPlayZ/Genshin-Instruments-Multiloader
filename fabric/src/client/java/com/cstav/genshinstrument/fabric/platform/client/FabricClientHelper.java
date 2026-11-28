package com.cstav.genshinstrument.fabric.platform.client;

import com.cstav.genshinstrument.platform.services.IClientHelper;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.function.Consumer;

@Environment(EnvType.CLIENT)
public class FabricClientHelper implements IClientHelper {

    @Override
    public KeyMapping registerKey(final KeyMapping key) {
        return KeyBindingHelper.registerKeyBinding(key);
    }

    @Override
    public void registerReloadListener(final ResourceLocation id, final Consumer<ResourceManager> onReload) {
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(
            new SimpleSynchronousResourceReloadListener() {
                @Override
                public ResourceLocation getFabricId() {
                    return id;
                }

                @Override
                public void onResourceManagerReload(final ResourceManager resourceManager) {
                    onReload.accept(resourceManager);
                }
            }
        );
    }

}
