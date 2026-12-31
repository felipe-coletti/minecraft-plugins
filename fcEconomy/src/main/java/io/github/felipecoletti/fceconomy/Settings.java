package io.github.felipecoletti.fceconomy;

import io.github.felipecoletti.fceconomy.domain.Money;
import org.bukkit.configuration.ConfigurationSection;

import java.util.IllformedLocaleException;
import java.util.Locale;

/** What {@code config.yml} says, already validated. */
public record Settings(Money startingBalance, Currency currency, int topSize) {
    /** Throws {@link IllegalArgumentException}, naming the option, when one is invalid. */
    public static Settings read(ConfigurationSection config) {
        String balance = config.getString("starting-balance", "");
        Money startingBalance = Money.parse(balance)
                .orElseThrow(() -> new IllegalArgumentException("starting-balance is not a valid amount: " + balance));
        int topSize = config.getInt("top-size");

        if (topSize < 1) {
            throw new IllegalArgumentException("top-size must be a whole number above zero");
        }

        Currency currency = new Currency(
                config.getString("currency.symbol", ""),
                config.getString("currency.singular", ""),
                config.getString("currency.plural", ""),
                locale(config.getString("currency.locale", "")));

        return new Settings(startingBalance, currency, topSize);
    }

    private static Locale locale(String tag) {
        try {
            return new Locale.Builder().setLanguageTag(tag).build();
        } catch (IllformedLocaleException exception) {
            throw new IllegalArgumentException("currency.locale is not a language tag: " + tag, exception);
        }
    }
}
