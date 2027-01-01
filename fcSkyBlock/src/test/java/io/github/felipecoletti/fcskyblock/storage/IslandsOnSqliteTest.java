package io.github.felipecoletti.fcskyblock.storage;

import io.github.felipecoletti.fcskyblock.domain.Expansions;
import io.github.felipecoletti.fcskyblock.domain.Growth;
import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import io.github.felipecoletti.fcskyblock.domain.Offer;
import io.github.felipecoletti.fcskyblock.domain.Outcome;
import io.github.felipecoletti.fcskyblock.domain.Plot;
import io.github.felipecoletti.fcskyblock.domain.Rules;
import io.github.felipecoletti.libraries.money.Wallet;
import io.github.felipecoletti.libraries.storage.StorageException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** The rules of the islands on the real database, so both are checked together. */
class IslandsOnSqliteTest {
    private static final UUID ALICE = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID CAROL = new UUID(0, 3);
    private static final Growth GROWTH = new Growth(3, 5, BigDecimal.TEN, BigDecimal.ONE);
    private static final Rules RULES = new Rules(GROWTH, 2, Duration.ofHours(24));

    @TempDir
    private Path folder;
    private final MovableClock clock = new MovableClock();
    private SqliteIslandStore store;
    private Islands islands;
    private Expansions expansions;
    private final FakeWallet wallet = new FakeWallet();

    @BeforeEach
    void open() {
        store = new SqliteIslandStore(folder.resolve("islands.db"));
        islands = new Islands(store, RULES, clock);
        expansions = new Expansions(islands, GROWTH, clock);
    }

    @AfterEach
    void close() {
        store.close();
    }

    @Test
    void aPlayerHasOneIsland() {
        assertEquals(Outcome.DONE, islands.create(ALICE));
        assertEquals(Outcome.HAS_ISLAND, islands.create(ALICE));
    }

    @Test
    void islandsSurviveARestart() {
        share();
        close();
        open();
        assertEquals(Optional.of(new Island(1, ALICE, Set.of(BOB), Set.of(), true)), islands.of(BOB));
        assertEquals(islands.of(ALICE), islands.at(8, 8));
    }

    @Test
    void anIslandStartsWithASquareOfChunks() {
        islands.create(ALICE);
        assertEquals(islands.of(ALICE), islands.at(31, -16));
        assertEquals(Optional.empty(), islands.at(32, 8));
        assertEquals(Optional.empty(), islands.at(8, -17));
        assertEquals(Optional.empty(), islands.at(520, 8));
    }

    @Test
    void aBoughtChunkIsOfTheIslandForGood() {
        share();
        wallet.balance = 21;
        assertEquals(Outcome.DONE, lookEast(BOB));
        assertEquals(new Plot(2, 0), offer(BOB).plot());
        assertEquals(Optional.empty(), islands.at(32, 8));
        assertEquals(Outcome.DONE, expansions.buy(BOB, wallet));
        assertEquals(11, wallet.balance);
        assertEquals(Outcome.NO_OFFER, expansions.buy(BOB, wallet));

        close();
        open();
        assertEquals(islands.of(ALICE), islands.at(47, 8));
        assertEquals(Optional.empty(), islands.at(47, 16));
        assertEquals(Optional.empty(), islands.at(48, 8));
        assertEquals(Outcome.AT_LIMIT, lookEast(ALICE));

        // From the corner of the bought chunk, the next one to the south costs more.
        assertEquals(Outcome.DONE, expansions.look(ALICE, 47, 15, 0, 1));
        assertEquals(new Plot(2, 1), offer(ALICE).plot());
        assertEquals(new BigDecimal(11), offer(ALICE).price());
        assertEquals(Outcome.DONE, expansions.buy(ALICE, wallet));
        assertEquals(0, wallet.balance);
    }

    @Test
    void anOfferEndsWithTimeOrWhenTheIslandChanges() {
        share();
        wallet.balance = 100;
        lookEast(ALICE);
        clock.now = clock.now.plus(Duration.ofMinutes(1));
        assertEquals(Outcome.NO_OFFER, expansions.buy(ALICE, wallet));

        lookEast(ALICE);
        lookEast(BOB);
        assertEquals(Outcome.DONE, expansions.buy(BOB, wallet));
        assertEquals(Outcome.NO_OFFER, expansions.buy(ALICE, wallet));

        expansions.look(BOB, 8, 8, 0, 1);
        islands.leave(BOB);
        assertEquals(Outcome.NO_OFFER, expansions.buy(BOB, wallet));
        assertEquals(90, wallet.balance);
    }

    @Test
    void chunksAreBoughtOnlyFromTheIsland() {
        assertEquals(Outcome.NO_ISLAND, lookEast(ALICE));
        islands.create(ALICE);
        assertEquals(Outcome.NOT_ON_ISLAND, expansions.look(ALICE, 32, 8, 1, 0));
        islands.create(BOB);
        assertEquals(Outcome.NOT_ON_ISLAND, lookEast(BOB));
    }

    @Test
    void aChunkThatWasNotPaidOrKeptChangesNothing() {
        islands.create(ALICE);
        wallet.balance = 9;
        lookEast(ALICE);
        assertEquals(Outcome.CANNOT_AFFORD, expansions.buy(ALICE, wallet));
        wallet.balance = 10;
        wallet.refuses = true;
        assertEquals(Outcome.PAYMENT_FAILED, expansions.buy(ALICE, wallet));
        wallet.refuses = false;
        close();
        assertThrows(StorageException.class, () -> expansions.buy(ALICE, wallet));
        assertEquals(10, wallet.balance);
        assertEquals(Optional.empty(), islands.at(32, 8));
        open();
    }

    @Test
    void anAbandonedIslandLosesItsChunks() {
        islands.create(ALICE);
        wallet.balance = 10;
        lookEast(ALICE);
        expansions.buy(ALICE, wallet);
        islands.leave(ALICE);
        assertEquals(Optional.empty(), islands.at(32, 8));
        clock.now = clock.now.plus(Duration.ofDays(1));
        islands.create(ALICE);
        assertEquals(Set.of(), islands.of(ALICE).orElseThrow().bought());
    }

    @Test
    void onlyWhoWasInvitedGetsIn() {
        islands.create(ALICE);
        assertEquals(Outcome.NOT_INVITED, islands.accept(BOB, ALICE));
        islands.invite(ALICE, BOB);
        assertEquals(Outcome.NOT_INVITED, islands.accept(CAROL, ALICE));
        assertEquals(Outcome.DONE, islands.accept(BOB, ALICE));
        assertEquals(islands.of(ALICE), islands.of(BOB));
        assertEquals(islands.of(ALICE), islands.at(8, 8));
    }

    @Test
    void anyoneVisitsUntilTheOwnerClosesIt() {
        assertEquals(Outcome.NOTHING_TO_VISIT, islands.visit(CAROL, ALICE));
        assertEquals(Outcome.NO_ISLAND, islands.setOpen(ALICE, false));
        share();
        assertEquals(Outcome.DONE, islands.visit(CAROL, BOB));
        assertEquals(Outcome.NOT_OWNER, islands.setOpen(BOB, false));
        assertEquals(Outcome.DONE, islands.setOpen(ALICE, false));
        assertEquals(Outcome.DONE, islands.setOpen(ALICE, false));

        // Still closed after a change and a restart.
        islands.kick(ALICE, BOB);
        assertEquals(Outcome.CLOSED, islands.visit(CAROL, ALICE));
        close();
        open();
        assertEquals(Outcome.CLOSED, islands.visit(CAROL, ALICE));
        assertEquals(Outcome.DONE, islands.visit(ALICE, ALICE));

        assertEquals(Outcome.DONE, islands.setOpen(ALICE, true));
        assertEquals(Outcome.DONE, islands.visit(CAROL, ALICE));
    }

    @Test
    void anInvitationEnds() {
        islands.create(ALICE);
        islands.invite(ALICE, BOB);
        clock.now = clock.now.plus(Duration.ofMinutes(5));
        assertEquals(Outcome.NOT_INVITED, islands.accept(BOB, ALICE));
    }

    @Test
    void anInvitationIsUsedOnce() {
        share();
        islands.kick(ALICE, BOB);
        assertEquals(Outcome.NOT_INVITED, islands.accept(BOB, ALICE));
    }

    @Test
    void aFullIslandTakesNobodyElse() {
        islands.create(ALICE);
        islands.invite(ALICE, BOB);
        islands.invite(ALICE, CAROL);
        islands.accept(BOB, ALICE);
        assertEquals(Outcome.FULL, islands.accept(CAROL, ALICE));
        assertEquals(Outcome.FULL, islands.invite(ALICE, CAROL));
    }

    @Test
    void onlyTheOwnerChoosesWhoSharesIt() {
        share();
        assertEquals(Outcome.NOT_OWNER, islands.invite(BOB, CAROL));
        assertEquals(Outcome.NOT_OWNER, islands.kick(BOB, ALICE));
        assertEquals(Outcome.NOT_MEMBER, islands.kick(ALICE, ALICE));
        assertEquals(Outcome.NO_ISLAND, islands.kick(CAROL, BOB));
        assertEquals(Outcome.DONE, islands.kick(ALICE, BOB));
        assertEquals(Optional.empty(), islands.of(BOB));
        assertEquals(Set.of(), islands.of(ALICE).orElseThrow().members());
    }

    @Test
    void membersLeaveAndTheOwnerGoesLast() {
        share();
        assertEquals(Outcome.HAS_MEMBERS, islands.leave(ALICE));
        assertEquals(Outcome.DONE, islands.leave(BOB));
        assertEquals(Outcome.DONE, islands.leave(ALICE));
        assertEquals(Outcome.NO_ISLAND, islands.leave(ALICE));
        assertEquals(Optional.empty(), islands.at(8, 8));
    }

    @Test
    void anotherIslandTakesTimeAndIsSomewhereElse() {
        islands.create(ALICE);
        islands.leave(ALICE);
        clock.now = clock.now.plus(Duration.ofHours(23));
        assertEquals(Outcome.TOO_SOON, islands.create(ALICE));
        assertEquals(Duration.ofHours(1), islands.cooldown(ALICE));
        close();
        open();
        assertEquals(Outcome.TOO_SOON, islands.create(ALICE));

        clock.now = clock.now.plus(Duration.ofHours(1));
        assertEquals(Outcome.DONE, islands.create(ALICE));
        assertEquals(2, islands.of(ALICE).orElseThrow().number());
    }

    @Test
    void anIslandThatCouldNotBeBuiltCostsNothing() {
        islands.create(ALICE);
        islands.undoCreation(islands.of(ALICE).orElseThrow());
        assertEquals(Optional.empty(), islands.of(ALICE));
        assertEquals(Outcome.DONE, islands.create(ALICE));
    }

    private void share() {
        islands.create(ALICE);
        islands.invite(ALICE, BOB);
        assertEquals(Outcome.DONE, islands.accept(BOB, ALICE));
    }

    private Outcome lookEast(UUID player) {
        return expansions.look(player, 8, 8, 1, 0);
    }

    private Offer offer(UUID player) {
        return expansions.offer(player).orElseThrow();
    }

    private static final class FakeWallet implements Wallet {
        private int balance;
        private boolean refuses;

        @Override
        public int decimals() {
            return 0;
        }

        @Override
        public boolean has(BigDecimal amount) {
            return balance >= amount.intValueExact();
        }

        @Override
        public boolean withdraw(BigDecimal amount) {
            balance -= refuses ? 0 : amount.intValueExact();

            return !refuses;
        }

        @Override
        public boolean deposit(BigDecimal amount) {
            balance += amount.intValueExact();

            return true;
        }
    }

    private static final class MovableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        @Override
        public Instant instant() {
            return now;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            throw new UnsupportedOperationException();
        }
    }
}
