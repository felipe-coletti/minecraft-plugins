package io.github.felipecoletti.fcspawn;

import io.github.felipecoletti.libraries.places.Place;
import io.github.felipecoletti.libraries.places.PlaceFile;
import io.github.felipecoletti.libraries.places.Places;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Keeps the spawn in a file. Safe for use by several threads. */
final class SpawnFile {
    private static final String HEADER = "Written by /setspawn.";

    private final Path file;
    private volatile Place spawn;

    /** Throws an {@link IllegalArgumentException}, saying what is wrong, when the file can't be understood. */
    SpawnFile(Path file) throws IOException {
        this.file = file;
        YamlConfiguration yaml = PlaceFile.read(file);

        if (!yaml.getKeys(false).isEmpty()) {
            spawn = Places.read(yaml);
        }
    }

    /** Empty until the staff sets it. */
    Optional<Place> spawn() {
        return Optional.ofNullable(spawn);
    }

    void set(Place replacement) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(HEADER));
        Places.write(replacement, yaml);
        PlaceFile.write(file, yaml);
        spawn = replacement;
    }
}
