package io.github.felipecoletti.libraries.mines;

import org.bukkit.Location;
import org.bukkit.World;

/** Turns an {@link Arrival} into a place of the server. */
public final class Arrivals {
    private Arrivals() {
    }

    /** Where players arrive at a mine, in its world. */
    public static Location of(Mine mine, World world) {
        Arrival arrival = mine.arrival();

        return new Location(world, arrival.x(), arrival.y(), arrival.z(), arrival.yaw(), arrival.pitch());
    }
}
