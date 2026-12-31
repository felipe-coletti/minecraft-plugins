package io.github.felipecoletti.fceconomy.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The rules of the economy.
 *
 * <p>Synchronized because other plugins may call Vault from any thread, and a balance must not change between being
 * read and being written.
 */
public final class Bank {
    private final AccountStore store;
    private final Money startingBalance;

    public Bank(AccountStore store, Money startingBalance) {
        this.store = store;
        this.startingBalance = startingBalance;
    }

    /** Opens an account with the starting balance, unless the player has one. Returns whether it was opened. */
    public synchronized boolean open(UUID id) {
        return store.create(id, startingBalance);
    }

    public synchronized void rename(UUID id, String name) {
        store.rename(id, name);
    }

    public synchronized Optional<UUID> findByName(String name) {
        return store.findByName(name);
    }

    public synchronized Optional<Money> balance(UUID id) {
        return store.balance(id);
    }

    public synchronized List<RankedAccount> richest(int limit) {
        return store.richest(limit);
    }

    public synchronized Outcome deposit(UUID id, Money amount) {
        Optional<Money> balance = store.balance(id);

        if (balance.isEmpty()) {
            return Outcome.NO_ACCOUNT;
        }

        return save(id, balance.get().plus(amount), Outcome.LIMIT_EXCEEDED);
    }

    public synchronized Outcome withdraw(UUID id, Money amount) {
        Optional<Money> balance = store.balance(id);

        if (balance.isEmpty()) {
            return Outcome.NO_ACCOUNT;
        }

        return save(id, balance.get().minus(amount), Outcome.INSUFFICIENT_FUNDS);
    }

    public synchronized Outcome set(UUID id, Money balance) {
        return store.balance(id).isEmpty() ? Outcome.NO_ACCOUNT : save(id, Optional.of(balance), Outcome.DONE);
    }

    /** Moves money between two accounts, in a single write. */
    public synchronized Outcome transfer(UUID from, UUID to, Money amount) {
        if (from.equals(to)) {
            return Outcome.SAME_ACCOUNT;
        }

        Optional<Money> payer = store.balance(from);
        Optional<Money> payee = store.balance(to);

        if (payer.isEmpty() || payee.isEmpty()) {
            return Outcome.NO_ACCOUNT;
        }

        Optional<Money> payerAfter = payer.get().minus(amount);
        Optional<Money> payeeAfter = payee.get().plus(amount);

        if (payerAfter.isEmpty()) {
            return Outcome.INSUFFICIENT_FUNDS;
        }

        if (payeeAfter.isEmpty()) {
            return Outcome.LIMIT_EXCEEDED;
        }

        store.save(Map.of(from, payerAfter.get(), to, payeeAfter.get()));

        return Outcome.DONE;
    }

    private Outcome save(UUID id, Optional<Money> balance, Outcome otherwise) {
        if (balance.isEmpty()) {
            return otherwise;
        }

        store.save(Map.of(id, balance.get()));

        return Outcome.DONE;
    }
}
