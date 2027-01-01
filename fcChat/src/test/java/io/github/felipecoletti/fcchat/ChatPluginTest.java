package io.github.felipecoletti.fcchat;

import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.chat.SignedMessage;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.Executor;
import java.util.function.BiFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

class ChatPluginTest {
    private static final ChatFormat FORMAT = ChatFormat.parse("[%rank%] <name>: <message>");

    private ServerMock server;
    private Player alice;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        alice = server.addPlayer("Alice");
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void showsTheValuesOfWhoWrites() {
        BiFunction<Player, String, String> values = (player, placeholder) -> "§a" + player.getName() + placeholder;
        assertEquals("[Alice%rank%] Alice: hi", shown(FORMAT, values, Runnable::run, true, "hi"));
    }

    @Test
    void whatPlayersWriteIsOnlyText() {
        assertEquals("[<red>] Alice: <red>%rank% <name> §c",
                shown(FORMAT, (player, placeholder) -> "<red>", Runnable::run, true, "<red>%rank% <name> §c"));
    }

    @Test
    void aMessageOnTheMainThreadDoesNotWaitForIt() {
        Executor busy = task -> fail("the main thread would wait for itself");
        assertEquals("[King] Alice: hi", shown(FORMAT, (player, placeholder) -> "King", busy, false, "hi"));
    }

    @Test
    void aBusyServerDoesNotHoldTheChat() {
        AsyncChatEvent event = event(true, "hi");
        ChatRenderer game = event.renderer();
        new ChatListener(FORMAT, (player, placeholder) -> "King", task -> { }).onChat(event);
        assertSame(game, event.renderer());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "<name>: ", "§a<name>: <message>", "%message%"})
    void refusesAnInvalidFormat(String text) {
        assertThrows(IllegalArgumentException.class, () -> ChatFormat.parse(text));
    }

    @Test
    void startsWithTheConfigurationItShips() {
        MockBukkit.createMockPlugin("PlaceholderAPI");
        Plugin plugin = MockBukkit.load(ChatPlugin.class);
        assertTrue(plugin.isEnabled());
    }

    private String shown(ChatFormat format, BiFunction<Player, String, String> values, Executor mainThread,
                         boolean async, String message) {
        AsyncChatEvent event = event(async, message);
        new ChatListener(format, values, mainThread).onChat(event);

        return PlainTextComponentSerializer.plainText().serialize(
                event.renderer().render(alice, alice.displayName(), event.message(), Audience.empty()));
    }

    private AsyncChatEvent event(boolean async, String message) {
        Set<Audience> viewers = new HashSet<>();
        Component text = Component.text(message);

        return new AsyncChatEvent(async, alice, viewers, ChatRenderer.defaultRenderer(), text,
                text, SignedMessage.system(message, text));
    }
}
