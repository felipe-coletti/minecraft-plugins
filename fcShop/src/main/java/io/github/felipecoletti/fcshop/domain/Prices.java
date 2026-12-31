package io.github.felipecoletti.fcshop.domain;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What the shop trades.
 *
 * @param items the prices by item, in the order they are shown
 * @param multipliers how many times the price each kind of player receives when they sell
 */
public record Prices(Map<String, Price> items, Map<String, BigDecimal> multipliers) {
    public Prices {
        items = Collections.unmodifiableMap(new LinkedHashMap<>(items));
        multipliers = Map.copyOf(multipliers);
        BigDecimal highest = highest(multipliers);

        items.forEach((item, price) -> {
            if (price.buy().isPresent() && price.sell().isPresent()
                    && price.sell().get().multiply(highest).compareTo(price.buy().get()) > 0) {
                throw new IllegalArgumentException(item + " sells for more than it costs"
                        + (highest.compareTo(BigDecimal.ONE) > 0 ? ", with the highest multiplier" : ""));
            }
        });
    }

    public BigDecimal highestMultiplier() {
        return highest(multipliers);
    }

    private static BigDecimal highest(Map<String, BigDecimal> multipliers) {
        return multipliers.values().stream().reduce(BigDecimal.ONE, BigDecimal::max);
    }
}
