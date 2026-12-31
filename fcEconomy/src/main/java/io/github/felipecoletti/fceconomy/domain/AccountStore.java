package io.github.felipecoletti.fceconomy.domain;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Where accounts are kept. A method that returns has already written what it was given. */
public interface AccountStore {
    /** Creates the account unless it exists. Returns whether it was created. */
    boolean create(UUID id, Money balance);

    /** Records the player's current name, taking it from any account that had it before. */
    void rename(UUID id, String name);

    Optional<UUID> findByName(String name);

    Optional<Money> balance(UUID id);

    /** Writes the balances of existing accounts: all of them or, on failure, none. */
    void save(Map<UUID, Money> balances);

    /** The accounts with the highest balances, richest first. */
    List<RankedAccount> richest(int limit);
}
