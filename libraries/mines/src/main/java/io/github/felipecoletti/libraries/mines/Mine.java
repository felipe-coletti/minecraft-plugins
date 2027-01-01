package io.github.felipecoletti.libraries.mines;

/** A place where players break blocks that come back. */
public interface Mine {
    String name();

    Area area();

    Arrival arrival();

    /** Whether who arrives at it has the feet or the head in an area. */
    default boolean arrivesIn(Area other) {
        int x = (int) Math.floor(arrival().x());
        int y = (int) Math.floor(arrival().y());
        int z = (int) Math.floor(arrival().z());

        return other.contains(area().world(), x, y, z) || other.contains(area().world(), x, y + 1, z);
    }
}
