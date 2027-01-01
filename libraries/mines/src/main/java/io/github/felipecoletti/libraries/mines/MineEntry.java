package io.github.felipecoletti.libraries.mines;

import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.places.Place;
import org.bukkit.Material;

import java.util.Map;

/**
 * What a file says of one mine. Its methods throw an {@link IllegalArgumentException}, which says what is wrong and
 * where.
 *
 * @param options everything that is written, by name
 */
public record MineEntry(String name, Area area, Place arrival, Monsters monsters, Map<?, ?> options) {
    public boolean has(String option) {
        return options.containsKey(option);
    }

    public int whole(String option, int min, int max) {
        return whole(options.get(option), option, min, max);
    }

    /** {@code what} is the name of the number in the message. */
    public int whole(Object content, String what, int min, int max) {
        if (content instanceof Integer number && number >= min && number <= max) {
            return number;
        }

        throw new IllegalArgumentException(name + ", " + what + ": \"" + content + "\" is not a whole number from "
                + min + " to " + max);
    }

    /** The name of a block that players can't be inside of. */
    public String block(Object content) {
        Material material = Material.matchMaterial(String.valueOf(content));

        if (material == null || !material.isBlock() || !material.isSolid()) {
            throw new IllegalArgumentException(name + ": there is no solid block " + content);
        }

        return material.getKey().getKey();
    }
}
