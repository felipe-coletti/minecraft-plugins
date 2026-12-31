package io.github.felipecoletti.fcshop.server;

import io.github.felipecoletti.fcshop.domain.Recipe;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.inventory.CookingRecipe;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.StonecuttingRecipe;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** The recipes of the server: crafting, cooking and stonecutting. */
public final class ServerRecipes {
    private ServerRecipes() {
    }

    public static Collection<Recipe> read(Server server) {
        List<Recipe> recipes = new ArrayList<>();

        for (Iterator<org.bukkit.inventory.Recipe> all = server.recipeIterator(); all.hasNext();) {
            org.bukkit.inventory.Recipe recipe = all.next();
            List<RecipeChoice> choices = choices(recipe);
            ItemStack result = recipe.getResult();

            if (!choices.isEmpty() && !result.isEmpty()) {
                recipes.add(new Recipe(choices.stream().map(ServerRecipes::items).toList(),
                        name(result.getType()), result.getAmount()));
            }
        }

        return recipes;
    }

    private static List<RecipeChoice> choices(org.bukkit.inventory.Recipe recipe) {
        return switch (recipe) {
            case ShapedRecipe shaped -> {
                Map<Character, RecipeChoice> byLetter = shaped.getChoiceMap();

                yield String.join("", shaped.getShape()).chars()
                        .mapToObj(letter -> byLetter.get((char) letter))
                        .filter(Objects::nonNull)
                        .toList();
            }
            case ShapelessRecipe shapeless -> shapeless.getChoiceList();
            case CookingRecipe<?> cooking -> List.of(cooking.getInputChoice());
            case StonecuttingRecipe stonecutting -> List.of(stonecutting.getInputChoice());
            default -> List.of();
        };
    }

    private static Set<String> items(RecipeChoice choice) {
        return switch (choice) {
            case RecipeChoice.MaterialChoice materials ->
                    materials.getChoices().stream().map(ServerRecipes::name).collect(Collectors.toSet());
            case RecipeChoice.ExactChoice stacks -> stacks.getChoices().stream()
                    .map(stack -> name(stack.getType())).collect(Collectors.toSet());
            default -> Set.of();
        };
    }

    private static String name(Material material) {
        return material.getKey().getKey();
    }
}
