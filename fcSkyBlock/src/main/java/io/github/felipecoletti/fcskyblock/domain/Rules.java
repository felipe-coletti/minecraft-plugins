package io.github.felipecoletti.fcskyblock.domain;

import java.time.Duration;

/**
 * What the server's owner chose.
 *
 * @param maxMembers how many players share an island, the owner included
 * @param cooldown how long a player waits to create another island
 */
public record Rules(int radius, int maxMembers, Duration cooldown) {
    private static final int MAX_RADIUS = 200;

    public Rules {
        if (radius < 1 || radius > MAX_RADIUS) {
            throw new IllegalArgumentException("radius must be from 1 to " + MAX_RADIUS);
        }

        if (maxMembers < 1) {
            throw new IllegalArgumentException("max-members must be a whole number above zero");
        }

        if (cooldown.isNegative()) {
            throw new IllegalArgumentException("hours-between-islands can't be negative");
        }
    }
}
