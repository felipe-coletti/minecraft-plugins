package io.github.felipecoletti.fcskyblock.domain;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Every island and the rules for having one. A player has or shares a single island.
 *
 * <p>All of them are kept in memory, because each block that someone touches asks whose island it is on. Used only
 * from the server's main thread.
 */
public final class Islands {
    private static final Duration INVITATION = Duration.ofMinutes(5);

    private final IslandStore store;
    private final Rules rules;
    private final Clock clock;
    private final Map<Cell, Island> byCell = new HashMap<>();
    private final Map<UUID, Island> byPlayer = new HashMap<>();
    private final Map<Invitation, Instant> invitations = new HashMap<>();

    public Islands(IslandStore store, Rules rules, Clock clock) {
        this.store = store;
        this.rules = rules;
        this.clock = clock;
        store.load().forEach(this::remember);
    }

    /** The island a player has or shares. */
    public Optional<Island> of(UUID player) {
        return Optional.ofNullable(byPlayer.get(player));
    }

    /** The island whose area a block is in. */
    public Optional<Island> at(int blockX, int blockZ) {
        Cell cell = Cell.at(blockX, blockZ);

        return Optional.ofNullable(byCell.get(cell))
                .filter(island -> island.covers(cell.plotAt(blockX, blockZ), rules.growth().start()));
    }

    /** The island whose reserved place a block is in, even where the island doesn't reach. */
    public Optional<Island> around(int blockX, int blockZ) {
        return Optional.ofNullable(byCell.get(Cell.at(blockX, blockZ)));
    }

    Optional<Island> numbered(long number) {
        return Optional.ofNullable(byCell.get(Cell.of(number)));
    }

    /** How long until the player can create an island, or zero. */
    public Duration cooldown(UUID player) {
        Duration left = store.lastCreation(player)
                .map(last -> Duration.between(clock.instant(), last.plus(rules.cooldown())))
                .orElse(Duration.ZERO);

        return left.isNegative() ? Duration.ZERO : left;
    }

    public Outcome create(UUID player) {
        if (byPlayer.containsKey(player)) {
            return Outcome.HAS_ISLAND;
        }

        if (!cooldown(player).isZero()) {
            return Outcome.TOO_SOON;
        }

        remember(store.create(player, clock.instant()));

        return Outcome.DONE;
    }

    /** Takes back the creation of an island that could not be built. */
    public void undoCreation(Island island) {
        store.undoCreation(island);
        forget(island);
    }

    public Outcome invite(UUID owner, UUID invited) {
        Island island = byPlayer.get(owner);

        if (island == null) {
            return Outcome.NO_ISLAND;
        }

        if (!island.owner().equals(owner)) {
            return Outcome.NOT_OWNER;
        }

        if (byPlayer.containsKey(invited)) {
            return Outcome.HAS_ISLAND;
        }

        if (island.size() >= rules.maxMembers()) {
            return Outcome.FULL;
        }

        Instant now = clock.instant();
        invitations.values().removeIf(end -> !now.isBefore(end));
        invitations.put(new Invitation(island.number(), invited), now.plus(INVITATION));

        return Outcome.DONE;
    }

    public Outcome accept(UUID player, UUID owner) {
        if (byPlayer.containsKey(player)) {
            return Outcome.HAS_ISLAND;
        }

        Island island = byPlayer.get(owner);

        if (island == null || !island.owner().equals(owner)) {
            return Outcome.NOT_INVITED;
        }

        Invitation invitation = new Invitation(island.number(), player);
        Instant end = invitations.get(invitation);

        if (end == null || !clock.instant().isBefore(end)) {
            return Outcome.NOT_INVITED;
        }

        if (island.size() >= rules.maxMembers()) {
            return Outcome.FULL;
        }

        store.addMember(island.number(), player);
        invitations.remove(invitation);
        remember(island.with(player));

        return Outcome.DONE;
    }

    public Outcome kick(UUID owner, UUID member) {
        Island island = byPlayer.get(owner);

        if (island == null) {
            return Outcome.NO_ISLAND;
        }

        if (!island.owner().equals(owner)) {
            return Outcome.NOT_OWNER;
        }

        if (!island.members().contains(member)) {
            return Outcome.NOT_MEMBER;
        }

        remove(island, member);

        return Outcome.DONE;
    }

    /** Leaves the island. An owner who is alone abandons it: from then on, it belongs to nobody. */
    public Outcome leave(UUID player) {
        Island island = byPlayer.get(player);

        if (island == null) {
            return Outcome.NO_ISLAND;
        }

        if (!island.owner().equals(player)) {
            remove(island, player);
            return Outcome.DONE;
        }

        if (island.size() > 1) {
            return Outcome.HAS_MEMBERS;
        }

        store.delete(island.number());
        forget(island);

        return Outcome.DONE;
    }

    /** Opens the island to visits or closes it. */
    public Outcome setOpen(UUID owner, boolean open) {
        Island island = byPlayer.get(owner);

        if (island == null) {
            return Outcome.NO_ISLAND;
        }

        if (!island.owner().equals(owner)) {
            return Outcome.NOT_OWNER;
        }

        store.setOpen(island.number(), open);
        remember(island.opened(open));

        return Outcome.DONE;
    }

    /** Whether a player can go to the island that a host has or shares. Whoever shares it always can. */
    public Outcome visit(UUID player, UUID host) {
        Island island = byPlayer.get(host);

        if (island == null) {
            return Outcome.NOTHING_TO_VISIT;
        }

        return island.open() || island.has(player) ? Outcome.DONE : Outcome.CLOSED;
    }

    void expand(Island island, Plot plot) {
        store.addPlot(island.number(), plot);
        remember(island.with(plot));
    }

    private void remove(Island island, UUID member) {
        store.removeMember(member);
        byPlayer.remove(member);
        remember(island.without(member));
    }

    private void remember(Island island) {
        byCell.put(island.cell(), island);
        byPlayer.put(island.owner(), island);
        island.members().forEach(member -> byPlayer.put(member, island));
    }

    private void forget(Island island) {
        byCell.remove(island.cell());
        byPlayer.remove(island.owner());
    }

    private record Invitation(long island, UUID invited) {
    }
}
