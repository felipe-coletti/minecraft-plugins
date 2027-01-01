package io.github.felipecoletti.fcarena.domain;

import java.util.UUID;

/** Two players who fight each other in an arena by invitation. */
public record Match(Arena arena, UUID host, UUID guest) {
    public UUID rivalOf(UUID player) {
        return player.equals(host) ? guest : host;
    }

    boolean has(UUID player) {
        return player.equals(host) || player.equals(guest);
    }
}
