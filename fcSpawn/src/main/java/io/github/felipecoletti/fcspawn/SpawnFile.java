package io.github.felipecoletti.fcspawn;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Optional;

/** Keeps the spawn in a file. Safe for use by several threads. */
final class SpawnFile {
    private static final String HEADER = "Written by /setspawn.";

    private final Path file;
    private volatile Spawn spawn;

    /** Throws an {@link IllegalArgumentException}, saying what is wrong, when the file can't be understood. */
    SpawnFile(Path file) throws IOException {
        this.file = file;

        if (Files.exists(file)) {
            spawn = parse(Files.readString(file));
        }
    }

    /** Empty until the staff sets it. */
    Optional<Spawn> spawn() {
        return Optional.ofNullable(spawn);
    }

    void set(Spawn replacement) throws IOException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(HEADER));
        yaml.set("world", replacement.world());
        yaml.set("x", replacement.x());
        yaml.set("y", replacement.y());
        yaml.set("z", replacement.z());
        yaml.set("yaw", replacement.yaw());
        yaml.set("pitch", replacement.pitch());

        // In another file first, so a crash in the middle doesn't leave half of it.
        Path written = file.resolveSibling(file.getFileName() + ".new");
        Files.createDirectories(file.getParent());
        Files.writeString(written, yaml.saveToString());
        Files.move(written, file, StandardCopyOption.REPLACE_EXISTING);
        spawn = replacement;
    }

    private static Spawn parse(String text) {
        YamlConfiguration yaml = new YamlConfiguration();

        try {
            yaml.loadFromString(text);
        } catch (InvalidConfigurationException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }

        if (!(yaml.get("world") instanceof String world)) {
            throw new IllegalArgumentException("world is missing");
        }

        return new Spawn(world, number(yaml, "x"), number(yaml, "y"), number(yaml, "z"), (float) number(yaml, "yaw"),
                (float) number(yaml, "pitch"));
    }

    private static double number(YamlConfiguration yaml, String name) {
        if (yaml.get(name) instanceof Number number && Double.isFinite(number.doubleValue())) {
            return number.doubleValue();
        }

        throw new IllegalArgumentException(name + " must be a number");
    }
}
