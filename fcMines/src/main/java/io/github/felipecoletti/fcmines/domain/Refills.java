package io.github.felipecoletti.fcmines.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * When each mine is filled again. Safe for use by several threads.
 *
 * <p>Nobody knows what happened to a mine while the server was off or its settings were others, so each one starts
 * due.
 */
public final class Refills {
    private final Approvals approvals;
    private final Clock clock;
    private Mines mines;
    private Map<String, Status> statuses = new HashMap<>();

    public Refills(Mines mines, Approvals approvals, Clock clock) {
        this.approvals = approvals;
        this.clock = clock;
        replace(mines);
    }

    public synchronized Mines mines() {
        return mines;
    }

    /** Starts over with other mines. */
    public synchronized void replace(Mines replacement) {
        mines = replacement;
        statuses = new HashMap<>();
        mines.all().forEach(mine -> statuses.put(mine.name(), new Status()));
    }

    public synchronized boolean isApproved(Mine mine) {
        return approvals.isApproved(mine.name(), mine.area());
    }

    public synchronized void approve(Mine mine) {
        approvals.approve(mine.name(), mine.area());
    }

    /** The mines without approval, which are never filled. */
    public synchronized List<Mine> waiting() {
        return mines.all().stream().filter(mine -> !isApproved(mine)).toList();
    }

    /** The mines to fill now. */
    public synchronized List<Mine> due() {
        return mines.all().stream().filter(this::isDue).toList();
    }

    private boolean isDue(Mine mine) {
        Status status = statuses.get(mine.name());

        if (status.filling) {
            return false;
        }

        if (status.filledAt == null) {
            return isApproved(mine);
        }

        boolean late = !clock.instant().isBefore(status.filledAt.plus(mine.every()));

        // Still full: the time counts again, or the first block someone breaks would fill it.
        if (late && status.broken == 0) {
            status.filledAt = clock.instant();
            return false;
        }

        return late || percentLeft(mine) < mine.refillBelow();
    }

    public synchronized boolean isFilling(Mine mine) {
        return statuses.get(mine.name()).filling;
    }

    public synchronized void started(Mine mine) {
        Status status = statuses.get(mine.name());
        status.filling = true;
        status.filledAt = clock.instant();
        status.broken = 0;
    }

    public synchronized void finished(Mine mine) {
        statuses.get(mine.name()).filling = false;
    }

    public synchronized void blockBroken(Mine mine) {
        statuses.get(mine.name()).broken++;
    }

    /** Rounded up, so only an empty mine has zero. */
    public synchronized int percentLeft(Mine mine) {
        long volume = mine.area().volume();

        return (int) Math.ceilDiv(Math.max(0, volume - statuses.get(mine.name()).broken) * 100, volume);
    }

    /** How long until the time to fill it comes. */
    public synchronized Duration timeLeft(Mine mine) {
        Instant filledAt = statuses.get(mine.name()).filledAt;

        if (filledAt == null) {
            return Duration.ZERO;
        }

        Duration left = Duration.between(clock.instant(), filledAt.plus(mine.every()));

        return left.isNegative() ? Duration.ZERO : left;
    }

    private static final class Status {
        // Null until it is filled for the first time.
        private Instant filledAt;
        private long broken;
        private boolean filling;
    }
}
