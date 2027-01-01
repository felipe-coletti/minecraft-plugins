package io.github.felipecoletti.fcwarp;

import io.github.felipecoletti.libraries.places.Place;
import io.github.felipecoletti.libraries.places.PlaceFile;
import io.github.felipecoletti.libraries.places.Places;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Pattern;

/** The places with a name, kept in a file. What a method did is written by the time it returns. */
final class Warps {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]+");
    private static final String HEADER = "Written by /setwarp and /delwarp.";

    private final Path file;
    private Map<String, Place> places = new TreeMap<>();

    /** Throws an {@link IllegalArgumentException}, saying what is wrong, when the file can't be understood. */
    Warps(Path file) throws IOException {
        this.file = file;
        YamlConfiguration yaml = PlaceFile.read(file);

        for (String name : yaml.getKeys(false)) {
            ConfigurationSection section = yaml.getConfigurationSection(name);

            if (!isName(name) || section == null) {
                throw new IllegalArgumentException(name + " is not a warp");
            }

            try {
                places.put(name, Places.read(section));
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException(name + ": " + exception.getMessage(), exception);
            }
        }
    }

    /** Only what is also easy to write in a command and in a permission. */
    static boolean isName(String name) {
        return NAME.matcher(name).matches();
    }

    /** In alphabetical order. */
    List<String> names() {
        return List.copyOf(places.keySet());
    }

    Optional<Place> find(String name) {
        return Optional.ofNullable(places.get(name));
    }

    /** Creates a warp or moves the one with this name. */
    void set(String name, Place place) throws IOException {
        Map<String, Place> changed = new TreeMap<>(places);
        changed.put(name, place);
        write(changed);
    }

    /** Returns whether there was one. */
    boolean delete(String name) throws IOException {
        Map<String, Place> changed = new TreeMap<>(places);

        if (changed.remove(name) == null) {
            return false;
        }

        write(changed);

        return true;
    }

    private void write(Map<String, Place> changed) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(HEADER));
        changed.forEach((name, place) -> Places.write(place, yaml.createSection(name)));
        PlaceFile.write(file, yaml);
        places = changed;
    }
}
