package io.github.felipecoletti.fcrankup.domain;

import java.math.BigDecimal;

/**
 * A rank a player can buy.
 *
 * @param group the group of the permission plugin that holds who has the rank
 */
public record Rank(String group, String name, BigDecimal cost) {
    public Rank {
        if (group.isBlank() || name.isBlank()) {
            throw new IllegalArgumentException("a rank needs a group and a name");
        }

        if (cost.signum() <= 0) {
            throw new IllegalArgumentException("the cost of " + name + " must be above zero");
        }
    }
}
