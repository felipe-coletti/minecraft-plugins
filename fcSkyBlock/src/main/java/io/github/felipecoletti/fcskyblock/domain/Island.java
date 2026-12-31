package io.github.felipecoletti.fcskyblock.domain;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * An island and who shares it.
 *
 * @param number decides where it is, so it is never used again, not even after the island is abandoned
 * @param members who shares it, without the owner
 */
public record Island(long number, UUID owner, Set<UUID> members) {
    public Island {
        members = Set.copyOf(members);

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

    Island with(UUID player) {
        Set<UUID> changed = new HashSet<>(members);
        changed.add(player);

        return new Island(number, owner, changed);
    }

    Island without(UUID player) {
        Set<UUID> changed = new HashSet<>(members);
        changed.remove(player);

        return new Island(number, owner, changed);
    }
}
