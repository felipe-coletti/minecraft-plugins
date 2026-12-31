package io.github.felipecoletti.fcskyblock.world;

import io.github.felipecoletti.fcskyblock.domain.Cell;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.concurrent.CompletableFuture;

/** Takes players to islands. */
public final class Travel {
    private final World world;

    public Travel(World world) {
        this.world = world;
    }

    /** Takes a player to the top of the middle of an island. Completes with whether they got there. */
    public CompletableFuture<Boolean> to(Cell cell, Player player) {
        int x = cell.centerX();
        int z = cell.centerZ();

        return world.getChunkAtAsync(x >> 4, z >> 4).thenCompose(chunk -> player.teleportAsync(
                new Location(world, x + 0.5, world.getHighestBlockYAt(x, z) + 1, z + 0.5)));
    }
}
