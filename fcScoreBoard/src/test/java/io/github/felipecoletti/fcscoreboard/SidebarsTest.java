package io.github.felipecoletti.fcscoreboard;

import io.github.felipecoletti.libraries.templates.Template;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What is drawn for each player, on a simulated server. PaperPanelTest checks the drawing. */
class SidebarsTest {
    private final List<String> drawn = new ArrayList<>();
    private int coins = 5;
    private ServerMock server;
    private Sidebars sidebars;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        Settings settings = new Settings(20, Template.parse("Title"),
                List.of(Template.parse("Hi, %name%"), Template.parse("Coins: %coins%")));
        sidebars = new Sidebars(server, settings, player -> new RecordingPanel(player.getName()),
                (player, placeholder) -> placeholder.equals("%name%") ? player.getName() : Integer.toString(coins));
        server.getPluginManager().registerEvents(sidebars, MockBukkit.createMockPlugin());
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void drawsOnceAndThenOnlyWhatChanged() {
        server.addPlayer("Alice");
        sidebars.run();
        assertEquals(List.of("Alice title Title", "Alice 0 Hi, Alice", "Alice 1 Coins: 5"), drawn);

        drawn.clear();
        sidebars.run();
        assertEquals(List.of(), drawn);

        coins = 6;
        sidebars.run();
        assertEquals(List.of("Alice 1 Coins: 6"), drawn);
    }

    @Test
    void eachPlayerHasTheirOwn() {
        server.addPlayer("Alice");
        server.addPlayer("Bob");
        sidebars.run();
        assertTrue(drawn.containsAll(List.of("Alice 0 Hi, Alice", "Bob 0 Hi, Bob")));
        assertEquals(6, drawn.size());
    }

    @Test
    void whoComesBackGetsANewOne() {
        PlayerMock alice = server.addPlayer("Alice");
        sidebars.run();
        alice.disconnect();
        drawn.clear();
        sidebars.run();
        assertEquals(List.of(), drawn);

        alice.reconnect();
        sidebars.run();
        assertEquals(3, drawn.size());
    }

    @Test
    void startsWithTheConfigurationItShips() {
        MockBukkit.createMockPlugin("PlaceholderAPI");
        Plugin plugin = MockBukkit.load(ScoreBoardPlugin.class);
        assertTrue(plugin.isEnabled());
        assertEquals(6, Settings.read(plugin.getConfig()).lines().size());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "{update-interval: 0, title: a, lines: [a]}",
        "{update-interval: 20, title: a, lines: []}",
        "{update-interval: 20, title: a, lines: [1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16]}",
        "{update-interval: 20, title: '§aold code', lines: [a]}"
    })
    void refusesAnInvalidConfiguration(String yaml) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(yaml);
        assertThrows(IllegalArgumentException.class, () -> Settings.read(config));
    }

    private final class RecordingPanel implements Panel {
        private final String player;

        private RecordingPanel(String player) {
            this.player = player;
        }

        @Override
        public void title(Component text) {
            record("title", text);
        }

        @Override
        public void line(int index, Component text) {
            record(Integer.toString(index), text);
        }

        private void record(String place, Component text) {
            drawn.add(player + " " + place + " " + PlainTextComponentSerializer.plainText().serialize(text));
        }
    }
}
