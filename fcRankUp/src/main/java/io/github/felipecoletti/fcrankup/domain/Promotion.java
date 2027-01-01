package io.github.felipecoletti.fcrankup.domain;

import io.github.felipecoletti.libraries.money.Wallet;

import java.util.Optional;

/** How an attempt to buy the next rank ended. */
public sealed interface Promotion {
    /** The player paid and has the rank. */
    record Promoted(Rank rank) implements Promotion {
    }

    /** There is no rank left to buy. */
    record LastRank() implements Promotion {
    }

    record CannotAfford(Rank rank) implements Promotion {
    }

    /** The economy or the permission plugin refused. The player has the money and the rank from before. */
    record Failed(Rank rank) implements Promotion {
    }

    /** The player paid, didn't get the rank and couldn't be paid back. */
    record NotRefunded(Rank rank) implements Promotion {
    }

    /** Buys the next rank. */
    static Promotion attempt(Ladder ladder, Wallet wallet, Groups groups) {
        Optional<Rank> current = ladder.current(groups);
        Optional<Rank> next = ladder.after(current);

        if (next.isEmpty()) {
            return new LastRank();
        }

        Rank rank = next.get();

        if (!wallet.has(rank.cost())) {
            return new CannotAfford(rank);
        }

        // Charged first: a refund can be tried again by hand, but a free rank would go unnoticed.
        if (!wallet.withdraw(rank.cost())) {
            return new Failed(rank);
        }

        if (!groups.add(rank.group())) {
            return wallet.deposit(rank.cost()) ? new Failed(rank) : new NotRefunded(rank);
        }

        // The old group goes last, so the player is never without a rank. If it stays, the highest one still counts.
        current.ifPresent(old -> groups.remove(old.group()));

        return new Promoted(rank);
    }
}
