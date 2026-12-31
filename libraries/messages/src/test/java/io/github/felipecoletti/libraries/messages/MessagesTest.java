package io.github.felipecoletti.libraries.messages;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MessagesTest {
    private final List<Component> sent = new ArrayList<>();
    private final Audience audience = new Audience() {
        @Override
        public void sendMessage(Component message) {
            sent.add(message.compact());
        }
    };
    private final YamlConfiguration texts = new YamlConfiguration();
    private final Messages messages = new Messages(texts);

    @Test
    void fillsValuesWithoutReadingTheirTags() {
        texts.set("hello", "<green>Hi, <name>");
        messages.send(audience, "hello", Messages.value("name", "<red>x"));
        assertEquals(List.of(Component.text("Hi, <red>x", NamedTextColor.GREEN)), sent);
    }

    @Test
    void sendsNothingWhenEmpty() {
        texts.set("hello", "");
        messages.send(audience, "hello");
        assertEquals(List.of(), sent);
    }

    @Test
    void refusesAMissingMessage() {
        assertThrows(IllegalArgumentException.class, () -> messages.send(audience, "hello"));
    }
}
