package com.cstav.genshinstrument.gametest.content;

import com.cstav.genshinstrument.block.partial.InstrumentBlockEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registers the blocks GameTests need but GI doesn't have. Only part of the GameTest mod.
 */
public class GameTestContent implements ModInitializer {

    private static final String NAMESPACE = "genshinstrument_gametest";

    private static final Identifier TEST_INSTRUMENT_ID = Identifier.fromNamespaceAndPath(NAMESPACE, "test_instrument");

    public static final TestInstrumentBlock TEST_INSTRUMENT = Registry.register(
        BuiltInRegistries.BLOCK, TEST_INSTRUMENT_ID,
        new TestInstrumentBlock(BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, TEST_INSTRUMENT_ID)))
    );

    public static final BlockEntityType<InstrumentBlockEntity> TEST_INSTRUMENT_BE = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, TEST_INSTRUMENT_ID,
        FabricBlockEntityTypeBuilder.create(TEST_INSTRUMENT::newBlockEntity, TEST_INSTRUMENT).build()
    );

    @Override
    public void onInitialize() {
        // Registers the content above by loading this class
    }

}
