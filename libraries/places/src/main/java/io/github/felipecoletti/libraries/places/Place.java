package io.github.felipecoletti.libraries.places;

/** Where players arrive and where they look. Its world may not be loaded. */
public record Place(String world, double x, double y, double z, float yaw, float pitch) {
}
