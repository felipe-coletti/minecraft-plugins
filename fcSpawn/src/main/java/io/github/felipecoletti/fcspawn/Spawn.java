package io.github.felipecoletti.fcspawn;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;

import java.util.Optional;

/** Where the spawn is and where players look when they arrive. */
record Spawn(String world, double x, double y, double z, float yaw, float pitch) {
    static Spawn at(Location place) {
        return new Spawn(place.getWorld().getName(), place.getX(), place.getY(), place.getZ(), place.getYaw(),
                place.getPitch());
    }

    /** Empty while its world is not loaded. */
    Optional<Location> in(Server server) {
        World loaded = server.getWorld(world);

        return Optional.ofNullable(loaded).map(found -> new Location(found, x, y, z, yaw, pitch));
    }
}
