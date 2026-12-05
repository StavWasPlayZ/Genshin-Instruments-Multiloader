package com.cstav.genshinstrument.gametest.content;

import com.cstav.genshinstrument.block.partial.InstrumentBlockEntity;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registers the blocks GameTests need but GI doesn't have. Only part of the GameTest mod.
 */
public class GameTestContent implements ModInitializer {

    private static final String NAMESPACE = "genshinstrument_gametest";

    public static final TestInstrumentBlock TEST_INSTRUMENT = Registry.register(
        BuiltInRegistries.BLOCK, ResourceLocation.fromNamespaceAndPath(NAMESPACE, "test_instrument"),
        new TestInstrumentBlock(BlockBehaviour.Properties.of())
    );

    public static final BlockEntityType<InstrumentBlockEntity> TEST_INSTRUMENT_BE = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(NAMESPACE, "test_instrument"),
        BlockEntityType.Builder.of(TEST_INSTRUMENT::newBlockEntity, TEST_INSTRUMENT).build(null)
    );

    @Override
    public void onInitialize() {
        // Registers the content above by loading this class
    }

}
