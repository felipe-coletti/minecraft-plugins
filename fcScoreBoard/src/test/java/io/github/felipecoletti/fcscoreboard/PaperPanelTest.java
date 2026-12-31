package io.github.felipecoletti.fcscoreboard;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * MockBukkit has no text for scores, so this imitates Paper's: a score starts to exist, at zero, as soon as anything
 * about it is set.
 */
class PaperPanelTest {
    private final Map<String, Integer> scores = new HashMap<>();
    private final Map<String, Component> texts = new HashMap<>();
    private final List<String> positioned = new ArrayList<>();

    /** Only for the constants of Bukkit, which need a server. */
    @BeforeEach
    void startServer() {
        MockBukkit.mock();
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void keepsTheLinesInOrderAndPositionsEachOnce() {
        PaperPanel panel = new PaperPanel(fake(Player.class, (proxy, method, arguments) -> null), scoreboard());
        panel.line(0, Component.text("first"));
        panel.line(1, Component.text("second"));
        panel.line(2, Component.text("third"));
        panel.line(1, Component.text("changed"));

        List<Component> shown = scores.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .map(entry -> texts.get(entry.getKey()))
                .toList();
        assertEquals(List.of(Component.text("first"), Component.text("changed"), Component.text("third")), shown);
        assertEquals(3, positioned.size());
    }

    private Scoreboard scoreboard() {
        Objective objective = fake(Objective.class, (proxy, method, arguments) ->
                method.getName().equals("getScore") ? score((String) arguments[0]) : null);

        return fake(Scoreboard.class, (proxy, method, arguments) -> objective);
    }

    private Score score(String entry) {
        return fake(Score.class, (proxy, method, arguments) -> {
            switch (method.getName()) {
                case "isScoreSet" -> {
                    return scores.containsKey(entry);
                }
                case "setScore" -> {
                    scores.put(entry, (Integer) arguments[0]);
                    positioned.add(entry);
                }
                case "customName" -> {
                    scores.putIfAbsent(entry, 0);
                    texts.put(entry, (Component) arguments[0]);
                }
                default -> throw new UnsupportedOperationException(method.getName());
            }

            return null;
        });
    }

    private static <T> T fake(Class<T> type, InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }
}
