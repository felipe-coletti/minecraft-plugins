package io.github.felipecoletti.fcskyblock;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.ConfigurationSection;

/** Sends the messages of {@code config.yml}. */
public final class Messages {
    private final ConfigurationSection texts;

    public Messages(ConfigurationSection texts) {
        this.texts = texts;
    }

    /** Sends nothing when the message is empty. */
    public void send(Audience audience, String key, TagResolver... values) {
        String text = texts.getString(key);

        if (text == null) {
            throw new IllegalArgumentException("No message " + key);
        }

        if (!text.isEmpty()) {
            audience.sendMessage(MiniMessage.miniMessage().deserialize(text, values));
        }
    }

    /** A value for a message. It is shown as it is: tags inside it don't work. */
    public static TagResolver value(String name, String value) {
        return Placeholder.unparsed(name, value);
    }
}
