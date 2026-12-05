package com.cstav.genshinstrument.gametest;

import com.cstav.genshinstrument.GInstrumentMod;
import com.cstav.genshinstrument.item.GIItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;

import java.util.Map;
import java.util.function.Supplier;

/**
 * Checks that every recipe GI ships loads into the server's {@link RecipeManager}
 * and crafts the right instrument. Catches data-pack format changes, such as 1.21's
 * {@code recipes} → {@code recipe} folder rename and results switching to {@code "id"}.
 */
@SuppressWarnings("unused")
public class RecipeTests {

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


    private static void check(final GameTestHelper helper, final boolean condition, final String message) {
        if (!condition) {
            throw helper.assertionException(Component.literal(message));
        }
    }


    @GameTest
    public void everyRecipeCraftsItsInstrument(final GameTestHelper helper) {
        final RecipeManager recipes = helper.getLevel().recipeAccess();

        RECIPES.forEach((path, item) -> {
            final ResourceKey<Recipe<?>> id = ResourceKey.create(Registries.RECIPE,
                Identifier.fromNamespaceAndPath(GInstrumentMod.MODID, path)
            );
            final RecipeHolder<?> recipe = recipes.byKey(id)
                .orElseThrow(() -> helper.assertionException(Component.literal("recipe " + id.identifier() + " did not load")));

            // Recipes no longer expose their result; read it the way the recipe book shows it
            final ItemStack result = recipe.value().display().getFirst().result()
                .resolveForFirstStack(SlotDisplayContext.fromLevel(helper.getLevel()));
            check(helper, result.is(item.get()), "recipe " + id.identifier() + " crafts " + result + ", not " + item.get());
            check(helper, result.getCount() == 1, "recipe " + id.identifier() + " crafts " + result.getCount() + " items");
        });

        // Keeps the list above complete: a recipe added without being listed fails here
        final long loaded = recipes.getRecipes().stream()
            .filter((holder) -> holder.id().identifier().getNamespace().equals(GInstrumentMod.MODID))
            .count();
        check(helper, loaded == RECIPES.size(), "expected " + RECIPES.size() + " GI recipes, found " + loaded);

        helper.succeed();
    }

}
