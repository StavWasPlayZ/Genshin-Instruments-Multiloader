package com.cstav.genshinstrument.gametest;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.item.GIItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Checks that every recipe GI ships loads into the server's {@link RecipeManager}
 * and crafts the right instrument. Catches data-pack format changes, such as 1.21's
 * {@code recipes} → {@code recipe} folder rename and results switching to {@code "id"}.
 */
@SuppressWarnings("unused")
public class RecipeTests implements FabricGameTest {

    /** Every recipe in {@code data/genshinstrument/recipe}, by its path, to the item it crafts */
    private static final Map<String, Supplier<Item>> RECIPES = Map.of(
        "windsong_lyre", GIItems.WINDSONG_LYRE,
        "vintage_lyre", GIItems.VINTAGE_LYRE,
        "floral_zither", GIItems.FLORAL_ZITHER,
        "glorious_drum", GIItems.GLORIOUS_DRUM,
        "nightwind_horn", GIItems.NIGHTWIND_HORN,
        "ukulele", GIItems.UKULELE,
        "djem_djem_drum", GIItems.DJEM_DJEM_DRUM
    );


    private static void check(final boolean condition, final String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }


    @GameTest(template = EMPTY_STRUCTURE)
    public void everyRecipeCraftsItsInstrument(final GameTestHelper helper) {
        final RecipeManager recipes = helper.getLevel().getRecipeManager();

        RECIPES.forEach((path, item) -> {
            final ResourceLocation id = ResourceLocation.fromNamespaceAndPath(GInstrumentMod.MODID, path);
            final RecipeHolder<?> recipe = recipes.byKey(id)
                .orElseThrow(() -> new GameTestAssertException("recipe " + id + " did not load"));

            final ItemStack result = recipe.value().getResultItem(helper.getLevel().registryAccess());
            check(result.is(item.get()), "recipe " + id + " crafts " + result + ", not " + item.get());
            check(result.getCount() == 1, "recipe " + id + " crafts " + result.getCount() + " items");
        });

        // Keeps the list above complete: a recipe added without being listed fails here
        final long loaded = recipes.getRecipes().stream()
            .filter((holder) -> holder.id().getNamespace().equals(GInstrumentMod.MODID))
            .count();
        check(loaded == RECIPES.size(), "expected " + RECIPES.size() + " GI recipes, found " + loaded);

        helper.succeed();
    }

}
