package io.github.felipecoletti.fcspawn;

import io.github.felipecoletti.libraries.places.Places;
import io.papermc.paper.event.player.AsyncPlayerSpawnLocationEvent;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.Optional;

/** Brings to the spawn who joins for the first time and who dies without a bed. Early, so other plugins may differ. */
final class Entrance implements Listener {
    private final Server server;
    private final SpawnFile file;
    private final boolean everyJoin;

    /** {@code everyJoin} brings everyone who joins, not only the first time. */
    Entrance(Server server, SpawnFile file, boolean everyJoin) {
        this.server = server;
        this.file = file;
        this.everyJoin = everyJoin;
    }

    // Before the player is in the world, so they never see another place first.
    @EventHandler(priority = EventPriority.LOW)
    public void onJoin(AsyncPlayerSpawnLocationEvent event) {
        if (everyJoin || event.isNewPlayer()) {
            place().ifPresent(event::setSpawnLocation);
        }
    }

    @EventHandler(priority = EventPriority.LOW)
    public void onRespawn(PlayerRespawnEvent event) {
        if (!event.isBedSpawn() && !event.isAnchorSpawn()) {
            place().ifPresent(event::setRespawnLocation);
        }
    }

    private Optional<Location> place() {
        return file.spawn().flatMap(spawn -> Places.locate(spawn, server));
    }
}
