package io.github.felipecoletti.fcarena.domain;

import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.places.Place;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MatchesTest {
    private static final UUID ALICE = new UUID(0, 1);
    private static final UUID BOB = new UUID(0, 2);
    private static final UUID CAROL = new UUID(0, 3);
    private static final UUID DAVE = new UUID(0, 4);
    private static final Place PLACE = new Place("w", 1, 1, 1, 0, 0);
    private static final Arena DUEL =
            new Arena("duel", new Area("w", 0, 0, 0, 9, 9, 9), PLACE, Optional.of(PLACE));

    private final MovableClock clock = new MovableClock();
    private final Matches matches = new Matches(clock);

    @Test
    void onlyTheTwoOfAMatchThatStartedFight() {
        Match match = accepted();
        assertFalse(matches.mayFight(ALICE, BOB));
        assertFalse(matches.isFighting(ALICE));
        assertTrue(matches.start(match));
        assertTrue(matches.mayFight(ALICE, BOB));
        assertTrue(matches.mayFight(BOB, ALICE));
        assertFalse(matches.mayFight(ALICE, CAROL));
        assertFalse(matches.mayFight(CAROL, ALICE));
        assertEquals(List.of(match), matches.started());

        matches.end(match);
        assertFalse(matches.mayFight(ALICE, BOB));
        assertEquals(List.of(), matches.started());
        assertEquals(Optional.empty(), matches.of(BOB));
    }

    @Test
    void aMatchThatEndedBeforeItStartedNeverStarts() {
        Match match = accepted();
        matches.end(match);
        assertFalse(matches.start(match));
        assertFalse(matches.isFighting(ALICE));
    }

    @Test
    void anInvitationIsForOnePlayerOnceAndForAMinute() {
        assertEquals(Outcome.SELF, matches.invite(ALICE, ALICE, DUEL));
        matches.invite(ALICE, BOB, DUEL);
        assertEquals(Outcome.NOT_INVITED, matches.accept(CAROL, ALICE));
        assertEquals(Outcome.NOT_INVITED, matches.accept(ALICE, BOB));
        clock.now = clock.now.plus(Duration.ofMinutes(1));
        assertEquals(Outcome.NOT_INVITED, matches.accept(BOB, ALICE));

        Match match = accepted();
        matches.end(match);
        matches.free(DUEL);
        assertEquals(Outcome.NOT_INVITED, matches.accept(BOB, ALICE));
    }

    @Test
    void aPlayerIsInOneMatchAtATime() {
        matches.invite(CAROL, ALICE, DUEL);
        accepted();
        assertEquals(Outcome.BUSY, matches.accept(ALICE, CAROL));
        assertEquals(Outcome.BUSY, matches.invite(CAROL, BOB, DUEL));
    }

    @Test
    void anArenaIsTakenUntilItIsFree() {
        matches.invite(CAROL, DAVE, DUEL);
        Match match = accepted();
        assertEquals(Outcome.TAKEN, matches.accept(DAVE, CAROL));
        matches.end(match);
        assertEquals(Outcome.TAKEN, matches.accept(DAVE, CAROL));
        matches.free(DUEL);
        assertEquals(Outcome.DONE, matches.accept(DAVE, CAROL));
    }

    @Test
    void combatEndsWithTime() {
        Combat combat = new Combat(Duration.ofSeconds(10), clock);
        combat.hit(ALICE, BOB);
        clock.now = clock.now.plusSeconds(9);
        assertTrue(combat.has(ALICE) && combat.has(BOB));
        assertFalse(combat.has(CAROL));
        combat.forget(BOB);
        assertFalse(combat.has(BOB));
        clock.now = clock.now.plusSeconds(1);
        assertFalse(combat.has(ALICE));
    }

    private Match accepted() {
        assertEquals(Outcome.DONE, matches.invite(ALICE, BOB, DUEL));
        assertEquals(Outcome.DONE, matches.accept(BOB, ALICE));

        return matches.of(ALICE).orElseThrow();
    }

    private static final class MovableClock extends Clock {
        private Instant now = Instant.EPOCH;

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
