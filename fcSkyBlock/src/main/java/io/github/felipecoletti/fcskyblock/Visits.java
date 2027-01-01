package io.github.felipecoletti.fcskyblock;

import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import io.github.felipecoletti.fcskyblock.domain.Outcome;
import io.github.felipecoletti.fcskyblock.world.Travel;
import io.github.felipecoletti.fcskyblock.world.Visitors;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/** {@code /island visit}, {@code /island open} and {@code /island close}. */
final class Visits {
    private static final String BYPASS = "fcskyblock.bypass";

    private final Server server;
    private final Logger logger;
    private final Islands islands;
    private final Visitors visitors;
    private final Travel travel;
    private final Messages messages;

    Visits(Server server, Logger logger, Islands islands, Visitors visitors, Travel travel, Messages messages) {
        this.server = server;
        this.logger = logger;
        this.islands = islands;
        this.visitors = visitors;
        this.travel = travel;
        this.messages = messages;
    }

    /** The host doesn't need to be online, only to have been in the server. */
    void visit(Player player, String name) {
        UUID id = player.getUniqueId();
        OfflinePlayer host = server.getOfflinePlayerIfCached(name);
        Outcome outcome = host == null ? Outcome.NOTHING_TO_VISIT : islands.visit(id, host.getUniqueId());

        if (outcome != Outcome.DONE) {
            messages.send(player, outcome == Outcome.CLOSED ? "closed-to-visits" : "nothing-to-visit",
                    Messages.value("player", name));
            return;
        }

        Island island = islands.of(host.getUniqueId()).orElseThrow();
        String hostName = Objects.requireNonNullElse(host.getName(), name);

        travel.to(island.cell(), player).whenComplete((arrived, failure) -> {
            if (failure != null) {
                logger.log(Level.SEVERE, "Could not take " + player.getName() + " to an island", failure);
            }

            if (!Boolean.TRUE.equals(arrived)) {
                messages.send(player, "teleport-failed");
            } else if (island.has(id)) {
                messages.send(player, "home");
            } else {
                messages.send(player, "visiting", Messages.value("player", hostName));
                tellHosts(island, player.getName());
            }
        });
    }

    void open(Player player) {
        if (setOpen(player, true)) {
            messages.send(player, "opened");
        }
    }

    /** Who is visiting leaves too, except for the staff. */
    void close(Player player) {
        if (!setOpen(player, false)) {
            return;
        }

        messages.send(player, "closed");
        Location spawn = server.getWorlds().getFirst().getSpawnLocation();

        for (Player visitor : visitors.of(islands.of(player.getUniqueId()).orElseThrow())) {
            if (!visitor.hasPermission(BYPASS)) {
                visitor.teleportAsync(spawn);
                messages.send(visitor, "sent-away", Messages.value("player", player.getName()));
            }
        }
    }

    private boolean setOpen(Player player, boolean open) {
        Outcome outcome = islands.setOpen(player.getUniqueId(), open);

        if (outcome != Outcome.DONE) {
            messages.send(player, outcome == Outcome.NOT_OWNER ? "not-owner" : "no-island");
        }

        return outcome == Outcome.DONE;
    }

    private void tellHosts(Island island, String visitor) {
        server.getOnlinePlayers().stream()
                .filter(online -> island.has(online.getUniqueId()))
                .forEach(online -> messages.send(online, "visitor", Messages.value("player", visitor)));
    }
}
