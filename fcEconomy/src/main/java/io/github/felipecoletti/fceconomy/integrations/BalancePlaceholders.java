package io.github.felipecoletti.fceconomy.integrations;

import io.github.felipecoletti.fceconomy.Currency;
import io.github.felipecoletti.fceconomy.domain.Bank;
import io.github.felipecoletti.fceconomy.domain.Money;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/** {@code %fceconomy_balance%}, a plain number, and {@code %fceconomy_balance_formatted%}, as players see it. */
public final class BalancePlaceholders extends PlaceholderExpansion {
    private final Bank bank;
    private final Currency currency;
    private final String version;

    public BalancePlaceholders(Bank bank, Currency currency, String version) {
        this.bank = bank;
        this.currency = currency;
        this.version = version;
    }

    @Override
    public String getIdentifier() {
        return "fceconomy";
    }

    @Override
    public String getAuthor() {
        return "Felipe Coletti";
    }

    @Override
    public String getVersion() {
        return version;
    }

    /** Stays registered when PlaceholderAPI reloads. */
    @Override
    public boolean persist() {
        return true;
    }

    /** Null, which PlaceholderAPI leaves as the text was, for an unknown placeholder or without a player. */
    @Override
    public String onRequest(OfflinePlayer player, String name) {
        if (player == null) {
            return null;
        }

        return switch (name) {
            case "balance" -> balance(player).toDecimal().toPlainString();
            case "balance_formatted" -> currency.format(balance(player));
            default -> null;
        };
    }

    private Money balance(OfflinePlayer player) {
        return bank.balance(player.getUniqueId()).orElse(Money.ZERO);
    }
}
