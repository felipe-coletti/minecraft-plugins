package io.github.felipecoletti.fcskyblock.domain;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * An island and who shares it.
 *
 * @param number decides where it is, so it is never used again, not even after the island is abandoned
 * @param members who shares it, without the owner
 * @param bought the chunks it has besides the ones every island starts with
 * @param open whether anyone can visit it
 */
public record Island(long number, UUID owner, Set<UUID> members, Set<Plot> bought, boolean open) {
    public Island {
        members = Set.copyOf(members);
        bought = Set.copyOf(bought);

        if (members.contains(owner)) {
            throw new IllegalArgumentException("The owner is not one of the members");
        }
    }

    public Cell cell() {
        return Cell.of(number);
    }

    public boolean has(UUID player) {
        return owner.equals(player) || members.contains(player);
    }

    /** How many players share it, the owner included. */
    public int size() {
        return members.size() + 1;
    }

    /** Whether a chunk is part of it, when islands start with a square of this side. */
    boolean covers(Plot plot, int start) {
        return plot.isWithin(start) || bought.contains(plot);
    }

    Island with(Plot plot) {
        Set<Plot> changed = new HashSet<>(bought);
        changed.add(plot);

        return new Island(number, owner, members, changed, open);
    }

    Island with(UUID player) {
        Set<UUID> changed = new HashSet<>(members);
        changed.add(player);

        return new Island(number, owner, changed, bought, open);
    }

    Island without(UUID player) {
        Set<UUID> changed = new HashSet<>(members);
        changed.remove(player);

        return new Island(number, owner, changed, bought, open);
    }

    Island opened(boolean toVisits) {
        return new Island(number, owner, members, bought, toVisits);
    }
}
