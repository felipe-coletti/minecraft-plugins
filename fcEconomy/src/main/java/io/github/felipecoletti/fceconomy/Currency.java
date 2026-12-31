package io.github.felipecoletti.fceconomy;

import io.github.felipecoletti.fceconomy.domain.Money;
import io.github.felipecoletti.libraries.messages.Messages;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/** How money is named and written. */
public record Currency(String symbol, String singular, String plural, Locale locale) {
    /** Writes an amount, such as {@code $1,234.50}. */
    public String format(Money amount) {
        // Created on each call because a DecimalFormat can't be shared between threads.
        return symbol + new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(locale))
                .format(amount.toDecimal());
    }

    /** An amount for a message, as its value {@code <amount>}. */
    public TagResolver value(Money amount) {
        return Messages.value("amount", format(amount));
    }
}
