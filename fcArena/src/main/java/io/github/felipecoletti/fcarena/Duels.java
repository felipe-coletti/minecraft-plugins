package io.github.felipecoletti.fcarena;

import io.github.felipecoletti.fcarena.domain.Combat;
import io.github.felipecoletti.fcarena.domain.Match;
import io.github.felipecoletti.fcarena.domain.Matches;
import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.places.Place;
import io.github.felipecoletti.libraries.places.Places;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Takes the two players of a match to the arena, starts it and says who won. Each run sees who left the arena. */
final class Duels implements Runnable {
    private static final int TICKS = 20;
    private static final int SECONDS_BEFORE = 5;
    private static final int SECONDS_AFTER = 10;

    private final Plugin plugin;
    private final Matches matches;
    private final Combat combat;
    private final Messages messages;
    private final Map<UUID, Place> origins = new HashMap<>();

    Duels(Plugin plugin, Matches matches, Combat combat, Messages messages) {
        this.plugin = plugin;
        this.matches = matches;
        this.combat = combat;
        this.messages = messages;
    }

    /** Takes both to the arena of a match that was just accepted. */
    void prepare(Match match, Player host, Player guest) {
        send(host, match.arena().arrival(), guest);
        send(guest, match.arena().guestArrival().orElseThrow(), host);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> start(match), (long) SECONDS_BEFORE * TICKS);
    }

    private void send(Player player, Place arrival, Player rival) {
        origins.put(player.getUniqueId(), Places.of(player.getLocation()));
        // Who doesn't get there is out of the arena when the match starts, and loses it.
        Places.locate(arrival, plugin.getServer()).ifPresent(player::teleportAsync);
        messages.send(player, "match-soon", Messages.value("player", rival.getName()),
                Messages.value("seconds", Integer.toString(SECONDS_BEFORE)));
    }

    private void start(Match match) {
        if (matches.start(match)) {
            tell(match.host(), "match-started");
            tell(match.guest(), "match-started");
        }
    }

    /** Who leaves the arena loses. */
    @Override
    public void run() {
        for (Match match : matches.started()) {
            boolean hostIsOut = isOut(match.host(), match.arena().area());

            if (hostIsOut || isOut(match.guest(), match.arena().area())) {
                finish(match, hostIsOut ? match.host() : match.guest());
            }
        }
    }

    private boolean isOut(UUID id, Area area) {
        Player player = plugin.getServer().getPlayer(id);

        if (player == null) {
            return true;
        }

        Location place = player.getLocation();

        return !area.contains(place.getWorld().getName(), place.getBlockX(), place.getBlockY(), place.getBlockZ());
    }

    /** Ends the match of a player, if there is one, and the other wins. */
    void lose(Player player) {
        matches.of(player.getUniqueId()).ifPresent(match -> finish(match, player.getUniqueId()));
    }

    private void finish(Match match, UUID loser) {
        UUID winner = match.rivalOf(loser);
        matches.end(match);
        combat.forget(loser);
        combat.forget(winner);
        origins.remove(loser);
        Place origin = origins.remove(winner);
        tell(loser, "match-lost");
        tell(winner, "match-won");

        // Time to pick up what the other dropped, where items are not kept.
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            takeBack(winner, match, origin);
            matches.free(match.arena());
        }, (long) SECONDS_AFTER * TICKS);
    }

    private void takeBack(UUID winner, Match match, Place origin) {
        Player player = plugin.getServer().getPlayer(winner);

        if (player != null && !player.isDead() && !isOut(winner, match.arena().area())) {
            Optional.ofNullable(origin).flatMap(place -> Places.locate(place, plugin.getServer()))
                    .ifPresent(player::teleportAsync);
        }
    }

    private void tell(UUID id, String message) {
        Player player = plugin.getServer().getPlayer(id);

        if (player != null) {
            messages.send(player, message);
        }
    }
}
