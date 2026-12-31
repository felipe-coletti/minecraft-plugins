package io.github.felipecoletti.fcrankup.domain;

/** The money of one player. A change returns whether it was confirmed. */
public interface Wallet {
    boolean has(double amount);

    boolean withdraw(double amount);

    boolean deposit(double amount);
}
