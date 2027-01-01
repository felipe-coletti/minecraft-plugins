package io.github.felipecoletti.fcskyblock.domain;

import java.math.BigDecimal;
import java.time.Instant;

/** A chunk that a player can buy for an island, at a price that holds until a time. */
public record Offer(long island, Plot plot, BigDecimal price, Instant end) {
}
