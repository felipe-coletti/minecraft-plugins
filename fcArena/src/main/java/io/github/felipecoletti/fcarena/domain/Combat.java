package io.github.felipecoletti.fcarena.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Who hit or was hit by another player a moment ago. */
public final class Combat {
    private final Duration length;
    private final Clock clock;
    private final Map<UUID, Instant> ends = new HashMap<>();

    /** {@code length} is how long a player is in combat after each hit. */
    public Combat(Duration length, Clock clock) {
        this.length = length;
        this.clock = clock;
    }

    public void hit(UUID attacker, UUID victim) {
        Instant end = clock.instant().plus(length);
        ends.put(attacker, end);
        ends.put(victim, end);
    }

    public boolean has(UUID player) {
        Instant end = ends.get(player);

        return end != null && clock.instant().isBefore(end);
    }

    public void forget(UUID player) {
        ends.remove(player);
    }
}
