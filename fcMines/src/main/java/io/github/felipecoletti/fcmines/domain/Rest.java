package io.github.felipecoletti.fcmines.domain;

import java.time.Instant;

/**
 * An ore that was mined and will come back.
 *
 * @param ore the block, with all that describes it, such as the side it faces
 * @param meanwhile the block in its place
 */
public record Rest(Place place, String ore, String meanwhile, Instant until) {
}
