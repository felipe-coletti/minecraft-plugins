package io.github.felipecoletti.fcskyblock.domain;

import io.github.felipecoletti.libraries.money.Wallet;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The chunks that players buy for their islands. Anyone who shares an island can buy one for it.
 *
 * <p>Used only from the server's main thread.
 */
public final class Expansions {
    private static final Duration OFFER = Duration.ofMinutes(1);

    private final Islands islands;
    private final Growth growth;
    private final Clock clock;
    private final Map<UUID, Offer> offers = new HashMap<>();

    public Expansions(Islands islands, Growth growth, Clock clock) {
        this.islands = islands;
        this.growth = growth;
        this.clock = clock;
    }

    /**
     * Offers the first chunk that isn't of the island yet, from where the player is in the direction they look. One of
     * the steps is zero and the other is 1 or -1.
     */
    public Outcome look(UUID player, int blockX, int blockZ, int stepX, int stepZ) {
        offers.remove(player);
        Optional<Island> own = islands.of(player);

        if (own.isEmpty()) {
            return Outcome.NO_ISLAND;
        }

        if (!islands.at(blockX, blockZ).equals(own)) {
            return Outcome.NOT_ON_ISLAND;
        }

        Island island = own.get();
        Plot plot = island.cell().plotAt(blockX, blockZ);

        while (island.covers(plot, growth.start())) {
            plot = plot.next(stepX, stepZ);
        }

        if (!plot.isWithin(growth.max())) {
            return Outcome.AT_LIMIT;
        }

        offers.put(player, new Offer(island.number(), plot, price(island), clock.instant().plus(OFFER)));

        return Outcome.DONE;
    }

    /** What the player was last offered, if it still holds. */
    public Optional<Offer> offer(UUID player) {
        return Optional.ofNullable(offers.get(player)).filter(this::holds);
    }

    /** Buys what the player was offered. */
    public Outcome buy(UUID player, Wallet wallet) {
        Optional<Offer> held = offer(player);
        Optional<Island> own = islands.of(player);

        if (held.isEmpty() || own.isEmpty() || own.get().number() != held.get().island()) {
            return Outcome.NO_OFFER;
        }

        Offer offer = held.get();

        if (!wallet.has(offer.price())) {
            return Outcome.CANNOT_AFFORD;
        }

        if (!wallet.withdraw(offer.price())) {
            return Outcome.PAYMENT_FAILED;
        }

        try {
            islands.expand(own.get(), offer.plot());
        } catch (RuntimeException exception) {
            wallet.deposit(offer.price());
            throw exception;
        }

        offers.remove(player);

        return Outcome.DONE;
    }

    // Another member may have bought a chunk since, this one or another that made it more expensive.
    private boolean holds(Offer offer) {
        return clock.instant().isBefore(offer.end()) && islands.numbered(offer.island())
                .filter(island -> !island.covers(offer.plot(), growth.start()))
                .filter(island -> price(island).equals(offer.price()))
                .isPresent();
    }

    private BigDecimal price(Island island) {
        return growth.priceAfter(island.bought().size());
    }
}
