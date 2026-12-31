package io.github.felipecoletti.fceconomy;

import io.github.felipecoletti.fceconomy.domain.Money;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.ConfigurationSection;

/** Sends the messages of {@code config.yml}. */
public final class Messages {
    private final ConfigurationSection texts;
    private final Currency currency;

    public Messages(ConfigurationSection texts, Currency currency) {
        this.texts = texts;
        this.currency = currency;
    }

    public void send(Audience audience, String key, TagResolver... values) {
        String text = texts.getString(key);

        if (text == null) {
            throw new IllegalArgumentException("No message " + key);
        }

        audience.sendMessage(MiniMessage.miniMessage().deserialize(text, values));
    }

    /** A value for a message. It is shown as it is: tags inside it don't work, since players write some of them. */
    public static TagResolver value(String name, String value) {
        return Placeholder.unparsed(name, value);
    }

    public TagResolver amount(Money amount) {
        return value("amount", currency.format(amount));
    }
}
