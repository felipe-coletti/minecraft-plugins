package io.github.felipecoletti.fcskyblock.storage;

import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import io.github.felipecoletti.fcskyblock.domain.Outcome;
import io.github.felipecoletti.fcskyblock.domain.Rules;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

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

/** The rules of the islands on the real database, so both are checked together. */
class IslandsOnSqliteTest {
    private static final UUID ALICE = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID CAROL = new UUID(0, 3);
    private static final Rules RULES = new Rules(100, 2, Duration.ofHours(24));

    @TempDir
    private Path folder;
    private final MovableClock clock = new MovableClock();
    private SqliteIslandStore store;
    private Islands islands;

    @BeforeEach
    void open() {
        store = new SqliteIslandStore(folder.resolve("islands.db"));
        islands = new Islands(store, RULES, clock);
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
        assertEquals(Optional.of(new Island(1, ALICE, Set.of(BOB))), islands.of(BOB));
        assertEquals(islands.of(ALICE), islands.at(8, 8));
    }

    @Test
    void anIslandReachesOnlyItsRadius() {
        islands.create(ALICE);
        assertEquals(islands.of(ALICE), islands.at(108, -92));
        assertEquals(Optional.empty(), islands.at(109, 8));
        assertEquals(Optional.empty(), islands.at(520, 8));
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
