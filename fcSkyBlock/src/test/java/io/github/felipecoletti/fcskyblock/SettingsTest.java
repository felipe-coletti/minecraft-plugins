package io.github.felipecoletti.fcskyblock;

import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {
    private YamlConfiguration config;

    @BeforeEach
    void loadTheConfigurationItShips() throws IOException {
        MockBukkit.mock();

        try (Reader reader = new InputStreamReader(
                Objects.requireNonNull(getClass().getResourceAsStream("/config.yml")), StandardCharsets.UTF_8)) {
            config = YamlConfiguration.loadConfiguration(reader);
        }
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void readsTheConfigurationItShips() {
        Settings settings = Settings.read(config);
        assertEquals("skyblock", settings.world());
        assertEquals(new ItemStack(Material.LAVA_BUCKET), settings.chest().getFirst());
    }

    @ParameterizedTest
    @CsvSource({
        "world, ../world",
        "radius, 201",
        "radius, 0",
        "max-members, 0",
        "hours-between-islands, -1",
        "chest.not_an_item, 1",
        "chest.bread, 0"
    })
    void refusesAnInvalidOption(String option, String value) {
        config.set(option, value.matches("-?\\d+") ? Integer.valueOf(value) : value);
        String reason = assertThrows(IllegalArgumentException.class, () -> Settings.read(config)).getMessage();
        assertTrue(reason.startsWith(option.split("\\.")[0]), reason);
    }

    @Test
    void writesTheTimeLeftRoundedUp() {
        assertEquals("1h 0min", IslandCommand.format(Duration.ofMinutes(59).plusSeconds(1)));
        assertEquals("0h 1min", IslandCommand.format(Duration.ofSeconds(1)));
    }
}
