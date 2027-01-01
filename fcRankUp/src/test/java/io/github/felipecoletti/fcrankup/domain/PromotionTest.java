package io.github.felipecoletti.fcrankup.domain;

import io.github.felipecoletti.libraries.money.Wallet;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PromotionTest {
    private static final Rank MINER = new Rank("miner", "Miner", BigDecimal.TEN);
    private static final Rank KING = new Rank("king", "King", new BigDecimal(100));
    private static final Ladder LADDER = new Ladder("Novice", List.of(MINER, KING));

    private final FakeWallet wallet = new FakeWallet();
    private final FakeGroups groups = new FakeGroups();

    @Test
    void climbsOneRankAtATime() {
        wallet.balance = 110;
        assertEquals(new Promotion.Promoted(MINER), attempt());
        assertEquals(Set.of("miner"), groups.held);
        assertEquals(new Promotion.Promoted(KING), attempt());
        assertEquals(Set.of("king"), groups.held);
        assertEquals(0, wallet.balance);
        assertEquals(new Promotion.LastRank(), attempt());
    }

    @Test
    void chargesNothingFromWhoCannotAfford() {
        wallet.balance = 9.99;
        assertEquals(new Promotion.CannotAfford(MINER), attempt());
        assertEquals(9.99, wallet.balance);
        assertEquals(Set.of(), groups.held);
    }

    @Test
    void givesNoRankWhenTheChargeIsRefused() {
        wallet.balance = 10;
        wallet.refusesWithdrawals = true;
        assertEquals(new Promotion.Failed(MINER), attempt());
        assertEquals(Set.of(), groups.held);
    }

    @Test
    void returnsTheMoneyWhenTheGroupIsRefused() {
        wallet.balance = 10;
        groups.refusesAdditions = true;
        assertEquals(new Promotion.Failed(MINER), attempt());
        assertEquals(10, wallet.balance);
    }

    @Test
    void saysWhenTheMoneyCouldNotBeReturned() {
        wallet.balance = 10;
        wallet.refusesDeposits = true;
        groups.refusesAdditions = true;
        assertEquals(new Promotion.NotRefunded(MINER), attempt());
    }

    @Test
    void theHighestGroupCounts() {
        groups.held.addAll(Set.of("miner", "king"));
        assertEquals(Optional.of(KING), LADDER.current(groups));
    }

    @Test
    void refusesInvalidLadders() {
        assertInvalid(() -> new Rank("miner", "Miner", BigDecimal.ZERO));
        assertInvalid(() -> new Rank("", "Miner", BigDecimal.ONE));
        assertInvalid(() -> new Ladder("Novice", List.of()));
        assertInvalid(() -> new Ladder("Novice", List.of(MINER, new Rank("MINER", "Other", BigDecimal.ONE))));
        assertInvalid(() -> new Ladder("Miner", List.of(MINER)));
    }

    private Promotion attempt() {
        return Promotion.attempt(LADDER, wallet, groups);
    }

    private static void assertInvalid(Runnable creation) {
        assertThrows(IllegalArgumentException.class, creation::run);
    }

    private static final class FakeWallet implements Wallet {
        private double balance;
        private boolean refusesWithdrawals;
        private boolean refusesDeposits;

        @Override
        public int decimals() {
            return 2;
        }

        @Override
        public boolean has(BigDecimal amount) {
            return balance >= amount.doubleValue();
        }

        @Override
        public boolean withdraw(BigDecimal amount) {
            if (refusesWithdrawals) {
                return false;
            }

            balance -= amount.doubleValue();

            return true;
        }

        @Override
        public boolean deposit(BigDecimal amount) {
            if (refusesDeposits) {
                return false;
            }

            balance += amount.doubleValue();

            return true;
        }
    }

    private static final class FakeGroups implements Groups {
        private final Set<String> held = new HashSet<>();
        private boolean refusesAdditions;

        @Override
        public boolean contains(String group) {
            return held.contains(group);
        }

        @Override
        public boolean add(String group) {
            return !refusesAdditions && held.add(group);
        }

        @Override
        public boolean remove(String group) {
            return held.remove(group);
        }
    }
}
