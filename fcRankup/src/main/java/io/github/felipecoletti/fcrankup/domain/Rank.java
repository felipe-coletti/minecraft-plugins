package io.github.felipecoletti.fcrankup.domain;

/**
 * A rank a player can buy.
 *
 * @param group the group of the permission plugin that holds who has the rank
 * @param cost a {@code double}, because that is how Vault exchanges amounts
 */
public record Rank(String group, String name, double cost) {
    public Rank {
        if (group.isBlank() || name.isBlank()) {
            throw new IllegalArgumentException("a rank needs a group and a name");
        }

        if (!Double.isFinite(cost) || cost <= 0) {
            throw new IllegalArgumentException("the cost of " + name + " must be above zero");
        }
    }
}
