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

        return world.getChunkAtAsync(x >> 4, z >> 4).thenCompose(chunk -> {
            int ground = world.getHighestBlockYAt(x, z);

            // While the island is still being built, the player would fall out of the world.
            return ground < world.getMinHeight()
                    ? CompletableFuture.completedFuture(false)
                    : player.teleportAsync(new Location(world, x + 0.5, ground + 1, z + 0.5));
        });
    }
}
