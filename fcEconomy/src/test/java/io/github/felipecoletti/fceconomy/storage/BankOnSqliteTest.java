package io.github.felipecoletti.fceconomy.storage;

import io.github.felipecoletti.fceconomy.domain.Bank;
import io.github.felipecoletti.fceconomy.domain.Money;
import io.github.felipecoletti.fceconomy.domain.Outcome;
import io.github.felipecoletti.fceconomy.domain.RankedAccount;
import io.github.felipecoletti.libraries.storage.StorageException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The rules of the bank on the real database, so both are checked together. */
class BankOnSqliteTest {
    private static final UUID ALICE = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID NOBODY = new UUID(0, 3);
    private static final Money START = new Money(100);

    @TempDir
    private Path folder;
    private SqliteAccountStore store;
    private Bank bank;

    @BeforeEach
    void openBank() {
        store = new SqliteAccountStore(folder.resolve("accounts.db"));
        bank = new Bank(store, START);
        bank.open(ALICE);
        bank.rename(ALICE, "Alice");
        bank.open(BOB);
        bank.rename(BOB, "Bob");
    }

    @AfterEach
    void closeStore() {
        store.close();
    }

    @Test
    void openingAgainKeepsTheBalance() {
        bank.deposit(ALICE, new Money(50));
        assertFalse(bank.open(ALICE));
        assertBalances(150, 100);
    }

    @Test
    void balancesSurviveARestart() {
        bank.deposit(ALICE, new Money(50));
        store.close();
        store = new SqliteAccountStore(folder.resolve("accounts.db"));
        bank = new Bank(store, START);
        assertBalances(150, 100);
    }

    @Test
    void transfersMoveMoney() {
        assertEquals(Outcome.DONE, bank.transfer(ALICE, BOB, new Money(100)));
        assertBalances(0, 200);
    }

    @Test
    void refusedTransfersChangeNothing() {
        assertEquals(Outcome.INSUFFICIENT_FUNDS, bank.transfer(ALICE, BOB, new Money(101)));
        assertEquals(Outcome.SAME_ACCOUNT, bank.transfer(ALICE, ALICE, new Money(1)));
        assertEquals(Outcome.NO_ACCOUNT, bank.transfer(ALICE, NOBODY, new Money(1)));
        assertBalances(100, 100);

        bank.set(BOB, Money.MAX);
        assertEquals(Outcome.LIMIT_EXCEEDED, bank.transfer(ALICE, BOB, new Money(1)));
        assertBalances(100, Money.MAX.cents());
    }

    @Test
    void refusedChangesChangeNothing() {
        assertEquals(Outcome.INSUFFICIENT_FUNDS, bank.withdraw(ALICE, new Money(101)));
        assertEquals(Outcome.LIMIT_EXCEEDED, bank.deposit(ALICE, Money.MAX));
        assertEquals(Outcome.NO_ACCOUNT, bank.deposit(NOBODY, new Money(1)));
        assertEquals(Outcome.NO_ACCOUNT, bank.withdraw(NOBODY, new Money(1)));
        assertEquals(Outcome.NO_ACCOUNT, bank.set(NOBODY, new Money(1)));
        assertBalances(100, 100);
    }

    @Test
    void aWriteThatFailsHalfwayIsUndone() {
        Map<UUID, Money> balances = new LinkedHashMap<>();
        balances.put(ALICE, Money.ZERO);
        balances.put(NOBODY, START);

        assertThrows(StorageException.class, () -> store.save(balances));
        assertBalances(100, 100);
    }

    @Test
    void findsNamesInAnyCase() {
        assertEquals(Optional.of(ALICE), bank.findByName("aLICE"));
    }

    @Test
    void aNameBelongsToWhoUsedItLast() {
        bank.rename(BOB, "alice");
        assertEquals(Optional.of(BOB), bank.findByName("Alice"));
        assertEquals(Optional.empty(), bank.findByName("Bob"));
    }

    @Test
    void ranksTheRichestFirst() {
        bank.deposit(BOB, new Money(1));
        assertEquals(
                List.of(new RankedAccount("Bob", new Money(101)), new RankedAccount("Alice", new Money(100))),
                bank.richest(10));
        assertEquals(1, bank.richest(1).size());
    }

    private void assertBalances(long alice, long bob) {
        assertEquals(Optional.of(new Money(alice)), bank.balance(ALICE));
        assertEquals(Optional.of(new Money(bob)), bank.balance(BOB));
    }
}
