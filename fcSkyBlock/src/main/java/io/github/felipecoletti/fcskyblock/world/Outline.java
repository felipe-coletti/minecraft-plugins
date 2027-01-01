package io.github.felipecoletti.fcskyblock.world;

import io.github.felipecoletti.fcskyblock.domain.Cell;
import io.github.felipecoletti.fcskyblock.domain.Plot;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

/** Shows a player where a chunk of an island is, with particles along its sides, for some seconds. */
public final class Outline {
    private static final int CHUNK = 16;
    private static final int TICKS_BETWEEN = 10;
    private static final int TIMES = 30;
    private static final int[] HEIGHTS = {0, 2, 4};

    private final Plugin plugin;

    public Outline(Plugin plugin) {
        this.plugin = plugin;
    }

    public void show(Player player, Cell cell, Plot plot) {
        // At the height the player is now, so it doesn't follow them.
        Location corner = new Location(player.getWorld(), cell.firstX(plot), player.getLocation().getBlockY(),
                cell.firstZ(plot));

        new BukkitRunnable() {
            private int left = TIMES;

            @Override
            public void run() {
                if (left-- == 0 || !player.isOnline() || !player.getWorld().equals(corner.getWorld())) {
                    cancel();
                    return;
                }

                draw(player, corner);
            }
        }.runTaskTimer(plugin, 0, TICKS_BETWEEN);
    }

    private static void draw(Player player, Location corner) {
        for (int height : HEIGHTS) {
            for (int along = 0; along <= CHUNK; along++) {
                dot(player, corner, along, height, 0);
                dot(player, corner, along, height, CHUNK);
                dot(player, corner, 0, height, along);
                dot(player, corner, CHUNK, height, along);
            }
        }
    }

    private static void dot(Player player, Location corner, int x, int y, int z) {
        player.spawnParticle(Particle.HAPPY_VILLAGER, corner.clone().add(x, y, z), 1, 0, 0, 0, 0);
    }
}
