package io.github.felipecoletti.libraries.places;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** A file of places, which the plugin writes. */
public final class PlaceFile {
    private PlaceFile() {
    }

    /** Empty when there is no file. Throws an {@link IllegalArgumentException} when it is not YAML. */
    public static YamlConfiguration read(Path file) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();

        if (Files.exists(file)) {
            try {
                yaml.loadFromString(Files.readString(file));
            } catch (InvalidConfigurationException exception) {
                throw new IllegalArgumentException(exception.getMessage(), exception);
            }
        }

        return yaml;
    }

    /** Replaces the file, in another one first, so a crash in the middle doesn't leave half of it. */
    public static void write(Path file, YamlConfiguration yaml) throws IOException {
        Path written = file.resolveSibling(file.getFileName() + ".new");
        Files.createDirectories(file.getParent());
        Files.writeString(written, yaml.saveToString());
        Files.move(written, file, StandardCopyOption.REPLACE_EXISTING);
    }
}
