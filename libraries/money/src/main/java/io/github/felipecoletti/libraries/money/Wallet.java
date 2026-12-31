package io.github.felipecoletti.libraries.money;

import java.math.BigDecimal;

/** The money of a player. A change that answers false did not happen. */
public interface Wallet {
    /** How many decimal places the money has. */
    int decimals();

    boolean has(BigDecimal amount);

    boolean withdraw(BigDecimal amount);

    boolean deposit(BigDecimal amount);
}
