package io.github.felipecoletti.libraries.messages;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.ConfigurationSection;

/** Sends the messages that the server's owner wrote in a configuration, in MiniMessage. */
public final class Messages {
    private final ConfigurationSection texts;

    /** {@code texts} has the messages by their keys. */
    public Messages(ConfigurationSection texts) {
        this.texts = texts;
    }

    /** Sends a message with its values. An empty one sends nothing; a missing one is an error of the plugin. */
    public void send(Audience audience, String key, TagResolver... values) {
        Component message = read(key, values);

        if (!message.equals(Component.empty())) {
            audience.sendMessage(message);
        }
    }

    /** A message with its values, for somewhere other than the chat. */
    public Component read(String key, TagResolver... values) {
        String text = texts.getString(key);

        if (text == null) {
            throw new IllegalArgumentException("No message " + key);
        }

        return MiniMessage.miniMessage().deserialize(text, values);
    }

    /** A value for a message. It is shown as it is: tags inside it don't work, since players write some of them. */
    public static TagResolver value(String name, String value) {
        return Placeholder.unparsed(name, value);
    }
}
