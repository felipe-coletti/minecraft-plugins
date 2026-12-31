package io.github.felipecoletti.fcrankup.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * The ranks, in the order they are bought.
 *
 * @param start the name of the rank of who has bought none
 */
public record Ladder(String start, List<Rank> ranks) {
    public Ladder {
        ranks = List.copyOf(ranks);

        if (start.isBlank()) {
            throw new IllegalArgumentException("the starting rank needs a name");
        }

        if (ranks.isEmpty()) {
            throw new IllegalArgumentException("there must be at least one rank to buy");
        }

        Set<String> groups = new HashSet<>();
        Set<String> names = new HashSet<>(Set.of(start));

        for (Rank rank : ranks) {
            // Permission plugins don't tell groups apart by case.
            if (!groups.add(rank.group().toLowerCase(Locale.ROOT))) {
                throw new IllegalArgumentException("two ranks use the group " + rank.group());
            }

            if (!names.add(rank.name())) {
                throw new IllegalArgumentException("two ranks are named " + rank.name());
            }
        }
    }

    /** The highest rank whose group the player is in. Empty for the starting rank. */
    public Optional<Rank> current(Groups groups) {
        return ranks.reversed().stream().filter(rank -> groups.contains(rank.group())).findFirst();
    }

    /** The rank after this one. Empty after the last. */
    public Optional<Rank> after(Optional<Rank> current) {
        int next = current.map(ranks::indexOf).orElse(-1) + 1;

        return next < ranks.size() ? Optional.of(ranks.get(next)) : Optional.empty();
    }

    public String name(Optional<Rank> rank) {
        return rank.map(Rank::name).orElse(start);
    }
}
