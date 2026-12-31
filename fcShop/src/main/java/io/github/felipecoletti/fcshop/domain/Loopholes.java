package io.github.felipecoletti.fcshop.domain;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.Set;

/** Finds items that a player could make from what the shop sells and sell back for more, forever. */
public final class Loopholes {
    // Prices compared as double: a difference this small is only rounding.
    private static final double TOLERANCE = 1e-6;
    // Longer than any chain of recipes. Some go around in circles, such as an ingot and its block.
    private static final int MAX_ROUNDS = 100;

    private Loopholes() {
    }

    /** The items, sorted. Doesn't count fuel nor what a recipe gives back, such as a bucket. */
    public static List<String> find(Prices prices, Collection<Recipe> recipes) {
        Map<String, Double> costs = new HashMap<>();
        prices.items().forEach((item, price) ->
                price.buy().ifPresent(buy -> costs.put(item, buy.doubleValue())));

        boolean changed = true;

        for (int round = 0; changed && round < MAX_ROUNDS; round++) {
            changed = false;

            for (Recipe recipe : recipes) {
                OptionalDouble cost = cost(recipe, costs);
                double known = costs.getOrDefault(recipe.result(), Double.POSITIVE_INFINITY);

                if (cost.isPresent() && cost.getAsDouble() < known - TOLERANCE) {
                    costs.put(recipe.result(), cost.getAsDouble());
                    changed = true;
                }
            }
        }

        double multiplier = prices.highestMultiplier().doubleValue();

        return prices.items().entrySet().stream()
                .filter(entry -> entry.getValue().sell().isPresent())
                .filter(entry -> entry.getValue().sell().get().doubleValue() * multiplier
                        > costs.getOrDefault(entry.getKey(), Double.POSITIVE_INFINITY) + TOLERANCE)
                .map(Map.Entry::getKey)
                .sorted()
                .toList();
    }

    private static OptionalDouble cost(Recipe recipe, Map<String, Double> costs) {
        double total = 0;

        for (Set<String> options : recipe.ingredients()) {
            total += options.stream().mapToDouble(item -> costs.getOrDefault(item, Double.POSITIVE_INFINITY))
                    .min().orElse(Double.POSITIVE_INFINITY);
        }

        return Double.isInfinite(total) ? OptionalDouble.empty() : OptionalDouble.of(total / recipe.amount());
    }
}
