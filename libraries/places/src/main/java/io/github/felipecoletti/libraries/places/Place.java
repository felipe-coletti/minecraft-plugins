package io.github.felipecoletti.libraries.places;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Optional;

/** Where players arrive and where they look. Unlike a {@link Location}, its world may not be loaded. */
public record Place(String world, double x, double y, double z, float yaw, float pitch) {
    public static Place at(Location location) {
        return new Place(location.getWorld().getName(), location.getX(), location.getY(), location.getZ(),
                location.getYaw(), location.getPitch());
    }

    /** Throws an {@link IllegalArgumentException}, saying what is wrong, when it is not as {@link #write} leaves it. */
    public static Place read(ConfigurationSection section) {
        if (!(section.get("world") instanceof String world)) {
            throw new IllegalArgumentException("world is missing");
        }

        return new Place(world, number(section, "x"), number(section, "y"), number(section, "z"),
                (float) number(section, "yaw"), (float) number(section, "pitch"));
    }

    public void write(ConfigurationSection section) {
        section.set("world", world);
        section.set("x", x);
        section.set("y", y);
        section.set("z", z);
        section.set("yaw", yaw);
        section.set("pitch", pitch);
    }

    /** Empty while its world is not loaded. */
    public Optional<Location> in(Server server) {
        World loaded = server.getWorld(world);

        return Optional.ofNullable(loaded).map(found -> new Location(found, x, y, z, yaw, pitch));
    }

    private static double number(ConfigurationSection section, String name) {
        if (section.get(name) instanceof Number number && Double.isFinite(number.doubleValue())) {
            return number.doubleValue();
        }

        throw new IllegalArgumentException(name + " must be a number");
    }
}
