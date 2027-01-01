package io.github.felipecoletti.fcskyblock;

import io.github.felipecoletti.fcskyblock.domain.Growth;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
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
import java.math.BigDecimal;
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

    @Test
    void whatTheFileDoesNotSayIsAsShipped() throws InvalidConfigurationException {
        YamlConfiguration file = new YamlConfiguration();
        file.loadFromString("{world: skyblock, chunks: {start: 5}, max-members: 4, hours-between-islands: 24}");
        file.setDefaults(config);
        Growth growth = Settings.read(file).rules().growth();
        assertEquals(new Growth(5, 13, new BigDecimal("1000.0"), new BigDecimal("100.0")), growth);
    }

    @ParameterizedTest
    @CsvSource({
        "world, ../world",
        "radius, 100",
        "chunks.start, 0",
        "chunks.start, 2",
        "chunks.start, 15",
        "chunks.max, 27",
        "chunks.start, three",
        "chunks.price, 0",
        "chunks.price, cheap",
        "chunks.price-increase, -1",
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
