package io.github.felipecoletti.libraries.places;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PlacesTest {
    @TempDir
    private Path folder;
    private ServerMock server;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void comesBackFromTheFile() throws IOException {
        // A name that YAML would read as something else.
        World world = server.addSimpleWorld("yes");
        Location location = new Location(world, 10.5, 64, -3.25, 90, 12.5F);
        Path file = folder.resolve("new").resolve("places.yml");
        assertEquals(Set.of(), PlaceFile.read(file).getKeys(false));

        YamlConfiguration yaml = new YamlConfiguration();
        Places.write(Places.of(location), yaml);
        PlaceFile.write(file, yaml);
        assertEquals(Optional.of(location), Places.locate(Places.read(PlaceFile.read(file)), server));
    }

    @Test
    void isNowhereWhileItsWorldIsNotLoaded() {
        assertEquals(Optional.empty(), Places.locate(new Place("gone", 1, 2, 3, 0, 0), server));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{}",
        "{world: w, x: 1, y: 2, z: 3, yaw: 0}",
        "{world: w, x: .nan, y: 2, z: 3, yaw: 0, pitch: 0}",
        "{world: w, x: a, y: 2, z: 3, yaw: 0, pitch: 0}"
    })
    void refusesWhatIsNotAPlace(String text) throws InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        assertThrows(IllegalArgumentException.class, () -> Places.read(yaml));
    }

    @Test
    void refusesAFileThatIsNotYaml() throws IOException {
        Path file = Files.writeString(folder.resolve("places.yml"), "{");
        assertThrows(IllegalArgumentException.class, () -> PlaceFile.read(file));
    }
}
