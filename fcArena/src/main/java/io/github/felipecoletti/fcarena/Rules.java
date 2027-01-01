package io.github.felipecoletti.fcarena;

import io.github.felipecoletti.fcarena.domain.Arena;
import io.github.felipecoletti.fcarena.domain.Arenas;
import io.github.felipecoletti.fcarena.domain.Combat;
import io.github.felipecoletti.fcarena.domain.Matches;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.function.Supplier;

/** Who may hurt whom, now. */
final class Rules {
    private final Supplier<Arenas> arenas;
    private final Matches matches;
    private final Combat combat;

    Rules(Supplier<Arenas> arenas, Matches matches, Combat combat) {
        this.arenas = arenas;
        this.matches = matches;
        this.combat = combat;
    }

    /** In a match, only the two of it. Otherwise, both must be in the same public arena. */
    boolean mayFight(Player player, Player other) {
        if (player.equals(other)) {
            return true;
        }

        if (isInMatch(player) || isInMatch(other)) {
            return matches.mayFight(player.getUniqueId(), other.getUniqueId());
        }

        Optional<Arena> arena = arena(player);

        return arena.filter(found -> !found.byInvitation()).isPresent() && arena.equals(arena(other));
    }

    /** Whether the player would be running away by leaving now. */
    boolean isFighting(Player player) {
        return matches.isFighting(player.getUniqueId())
                || combat.has(player.getUniqueId()) && arena(player).isPresent();
    }

    Optional<Arena> arena(Player player) {
        Location place = player.getLocation();

        return arenas.get().at(place.getWorld().getName(), place.getBlockX(), place.getBlockY(), place.getBlockZ());
    }

    private boolean isInMatch(Player player) {
        return matches.of(player.getUniqueId()).isPresent();
    }
}
