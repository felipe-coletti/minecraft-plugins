package io.github.felipecoletti.libraries.money;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.ServicesManager;

import java.math.BigDecimal;
import java.util.function.BooleanSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The economy plugin of the server, whichever it is.
 *
 * <p>It is looked up on each use, because it may start after this plugin or be replaced.
 */
public final class Money {
    private static final int MAX_DECIMALS = 2;

    private final ServicesManager services;
    private final Logger logger;

    public Money(ServicesManager services, Logger logger) {
        this.services = services;
        this.logger = logger;
    }

    public boolean isMissing() {
        return services.load(Economy.class) == null;
    }

    public String format(BigDecimal amount) {
        return format(amount.doubleValue());
    }

    public String format(double amount) {
        return economy().format(amount);
    }

    public double balance(OfflinePlayer player) {
        return economy().getBalance(player);
    }

    public Wallet wallet(OfflinePlayer player) {
        return new Wallet() {
            @Override
            public int decimals() {
                int decimals = economy().fractionalDigits();

                // Vault's -1 means as many as fit.
                return decimals < 0 ? MAX_DECIMALS : Math.min(decimals, MAX_DECIMALS);
            }

            @Override
            public boolean has(BigDecimal amount) {
                return economy().has(player, amount.doubleValue());
            }

            @Override
            public boolean withdraw(BigDecimal amount) {
                return confirmed("charge " + amount + " from", player,
                        () -> economy().withdrawPlayer(player, amount.doubleValue()).transactionSuccess());
            }

            @Override
            public boolean deposit(BigDecimal amount) {
                return confirmed("pay " + amount + " to", player,
                        () -> economy().depositPlayer(player, amount.doubleValue()).transactionSuccess());
            }
        };
    }

    // An exception of the other plugin counts as a refusal, so what was exchanged for the money is still returned.
    private boolean confirmed(String action, OfflinePlayer player, BooleanSupplier change) {
        RuntimeException cause = null;

        try {
            if (change.getAsBoolean()) {
                return true;
            }
        } catch (RuntimeException exception) {
            cause = exception;
        }

        logger.log(Level.SEVERE, "Could not " + action + " " + player.getName(), cause);

        return false;
    }

    private Economy economy() {
        Economy economy = services.load(Economy.class);

        if (economy == null) {
            throw new IllegalStateException("Vault lost its economy");
        }

        return economy;
    }
}
