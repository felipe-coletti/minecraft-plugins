package io.github.felipecoletti.fcshop;

import io.github.felipecoletti.fcshop.domain.Price;
import io.github.felipecoletti.fcshop.domain.Prices;
import io.github.felipecoletti.libraries.yaml.StrictYaml;
import org.bukkit.Material;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

/** Reads {@code prices.yml}. Anything it doesn't understand is an error, never skipped. */
final class PricesFile {
    private static final Pattern MULTIPLIER = Pattern.compile("[a-z0-9_-]+");
    private static final BigDecimal HIGHEST = BigDecimal.valueOf(1_000_000_000);

    private PricesFile() {
    }

    /** Throws an {@link IllegalArgumentException} that says what is wrong with the text. */
    static Prices parse(String text) {
        Map<?, ?> parts = StrictYaml.map(StrictYaml.read(text), "the file", Set.of("items", "multipliers"));
        Map<String, Price> items = new LinkedHashMap<>();
        StrictYaml.map(parts.get("items"), "items").forEach((key, value) -> {
            String item = item(String.valueOf(key));

            if (items.put(item, price(value, item)) != null) {
                throw new IllegalArgumentException(item + " is there twice");
            }
        });

        if (items.isEmpty()) {
            throw new IllegalArgumentException("there must be at least one item");
        }

        Map<String, BigDecimal> multipliers = new LinkedHashMap<>();
        StrictYaml.map(parts.get("multipliers"), "multipliers").forEach((key, value) -> {
            String name = String.valueOf(key);

            if (!MULTIPLIER.matcher(name).matches()) {
                throw new IllegalArgumentException("the multiplier " + name + " needs a name with only a to z, 0 to 9, "
                        + "_ and -");
            }

            multipliers.put(name, number(value, "the multiplier " + name));
        });

        return new Prices(items, multipliers);
    }

    private static String item(String name) {
        Material material = Material.matchMaterial(name);

        if (material == null || !material.isItem() || material.isAir()) {
            throw new IllegalArgumentException("there is no item " + name);
        }

        return material.getKey().getKey();
    }

    private static Price price(Object content, String item) {
        Map<?, ?> parts = StrictYaml.map(content, item, Set.of("buy", "sell"));

        if (parts.isEmpty()) {
            throw new IllegalArgumentException(item + " needs a price to buy, to sell or both");
        }

        return new Price(price(parts, "buy", item), price(parts, "sell", item));
    }

    private static Optional<BigDecimal> price(Map<?, ?> parts, String key, String item) {
        return parts.containsKey(key) ? Optional.of(number(parts.get(key), item + ", " + key)) : Optional.empty();
    }

    private static BigDecimal number(Object content, String place) {
        if (content instanceof Number) {
            try {
                BigDecimal number = new BigDecimal(content.toString()).stripTrailingZeros();

                if (number.signum() > 0 && number.scale() <= 2 && number.compareTo(HIGHEST) <= 0) {
                    return number;
                }
            } catch (NumberFormatException exception) {
                // Infinity and NaN, which are as wrong as the rest.
            }
        }

        throw new IllegalArgumentException(place + ": \"" + content + "\" is not a number like 1500 or 1.5, above zero, "
                + "with up to two decimal places and up to one billion");
    }
}
