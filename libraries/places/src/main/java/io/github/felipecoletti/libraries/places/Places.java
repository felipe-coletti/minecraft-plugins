package io.github.felipecoletti.libraries.places;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Optional;

/** Takes a {@link Place} to and from the server and its files. */
public final class Places {
    private Places() {
    }

    public static Place of(Location location) {
        return new Place(location.getWorld().getName(), location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch());
    }

    /** Empty while the world of the place is not loaded. */
    public static Optional<Location> locate(Place place, Server server) {
        World loaded = server.getWorld(place.world());

        return Optional.ofNullable(loaded)
                .map(world -> new Location(world, place.x(), place.y(), place.z(), place.yaw(), place.pitch()));
    }

    /** Throws an {@link IllegalArgumentException}, saying what is wrong, when it is not as {@link #write} leaves it. */
    public static Place read(ConfigurationSection section) {
        if (!(section.get("world") instanceof String world)) {
            throw new IllegalArgumentException("world is missing");
        }

        return new Place(world, number(section, "x"), number(section, "y"), number(section, "z"),
                (float) number(section, "yaw"), (float) number(section, "pitch"));
    }

    public static void write(Place place, ConfigurationSection section) {
        section.set("world", place.world());
        section.set("x", place.x());
        section.set("y", place.y());
        section.set("z", place.z());
        section.set("yaw", place.yaw());
        section.set("pitch", place.pitch());
    }

    private static double number(ConfigurationSection section, String name) {
        if (section.get(name) instanceof Number number && Double.isFinite(number.doubleValue())) {
            return number.doubleValue();
        }

        throw new IllegalArgumentException(name + " must be a number");
    }
}
