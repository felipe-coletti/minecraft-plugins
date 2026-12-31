package io.github.felipecoletti.fcmines.domain;

/** Where players arrive at a mine, in its world, and where they look. */
public record Arrival(double x, double y, double z, float yaw, float pitch) {
}
