package io.github.felipecoletti.fcrankup;

import io.github.felipecoletti.fcrankup.domain.Ladder;
import io.github.felipecoletti.fcrankup.domain.Rank;
import org.bukkit.configuration.ConfigurationSection;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Reads what {@code config.yml} says. */
public final class Settings {
    private Settings() {
    }

    /** Throws {@link IllegalArgumentException}, saying what is wrong, when the ranks are invalid. */
    public static Ladder ladder(ConfigurationSection config) {
        List<?> ranks = config.getList("ranks", List.of());

        return new Ladder(config.getString("starting-rank", ""), ranks.stream().map(Settings::rank).toList());
    }

    private static Rank rank(Object entry) {
        if (!(entry instanceof Map<?, ?> rank)) {
            throw new IllegalArgumentException("a rank needs a group, a name and a cost: " + entry);
        }

        if (!(rank.get("cost") instanceof Number cost) || !Double.isFinite(cost.doubleValue())) {
            throw new IllegalArgumentException("the cost of a rank must be a number: " + entry);
        }

        return new Rank(text(rank, "group"), text(rank, "name"), BigDecimal.valueOf(cost.doubleValue()));
    }

    private static String text(Map<?, ?> rank, String key) {
        Object value = rank.get(key);

        return value == null ? "" : value.toString();
    }
}
