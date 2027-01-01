package io.github.felipecoletti.fcarena.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Invitations and the matches they lead to. A match is accepted, starts and ends; its arena is then taken until
 * {@link #free}, so the winner has time to leave.
 */
public final class Matches {
    private static final Duration INVITATION = Duration.ofMinutes(1);

    private final Clock clock;
    private final Map<Pair, Invitation> invitations = new HashMap<>();
    private final Map<UUID, Match> byPlayer = new HashMap<>();
    private final Set<Match> started = new HashSet<>();
    private final Set<String> taken = new HashSet<>();

    public Matches(Clock clock) {
        this.clock = clock;
    }

    /** A new invitation to the same player takes the place of the one before. */
    public Outcome invite(UUID host, UUID guest, Arena arena) {
        if (host.equals(guest)) {
            return Outcome.SELF;
        }

        if (byPlayer.containsKey(host) || byPlayer.containsKey(guest)) {
            return Outcome.BUSY;
        }

        Instant now = clock.instant();
        invitations.values().removeIf(invitation -> !now.isBefore(invitation.end()));
        invitations.put(new Pair(host, guest), new Invitation(arena, now.plus(INVITATION)));

        return Outcome.DONE;
    }

    /** When it is done, both are in a match that has not started. */
    public Outcome accept(UUID guest, UUID host) {
        Pair pair = new Pair(host, guest);
        Invitation invitation = invitations.get(pair);

        if (invitation == null || !clock.instant().isBefore(invitation.end())) {
            return Outcome.NOT_INVITED;
        }

        if (byPlayer.containsKey(host) || byPlayer.containsKey(guest)) {
            return Outcome.BUSY;
        }

        if (!taken.add(invitation.arena().name())) {
            return Outcome.TAKEN;
        }

        invitations.remove(pair);
        Match match = new Match(invitation.arena(), host, guest);
        byPlayer.put(host, match);
        byPlayer.put(guest, match);

        return Outcome.DONE;
    }

    /** The match of a player, until it ends. */
    public Optional<Match> of(UUID player) {
        return Optional.ofNullable(byPlayer.get(player));
    }

    /** The matches that started and have not ended. */
    public List<Match> started() {
        return List.copyOf(started);
    }

    /** Returns whether it started: it may have ended before. */
    public boolean start(Match match) {
        return match.equals(byPlayer.get(match.host())) && started.add(match);
    }

    public boolean isFighting(UUID player) {
        return of(player).filter(started::contains).isPresent();
    }

    public boolean mayFight(UUID player, UUID other) {
        return of(player).filter(match -> started.contains(match) && match.has(other)).isPresent();
    }

    public void end(Match match) {
        started.remove(match);
        byPlayer.remove(match.host(), match);
        byPlayer.remove(match.guest(), match);
    }

    /** Lets another match use the arena. */
    public void free(Arena arena) {
        taken.remove(arena.name());
    }

    private record Pair(UUID host, UUID guest) {
    }

    private record Invitation(Arena arena, Instant end) {
    }
}
