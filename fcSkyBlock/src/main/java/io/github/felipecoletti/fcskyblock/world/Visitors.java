package io.github.felipecoletti.fcskyblock.world;

import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.util.List;
import java.util.Optional;

/** Who is on an island that they don't share. */
public final class Visitors implements Listener {
    private final World world;
    private final Islands islands;

    public Visitors(World world, Islands islands) {
        this.world = world;
        this.islands = islands;
    }

    /** The visitors around an island now. */
    public List<Player> of(Island island) {
        return world.getPlayers().stream()
                .filter(player -> visited(player).filter(island::equals).isPresent())
                .toList();
    }

    /** A visitor who dies keeps everything. Otherwise, a trap would give their things to the owner of the island. */
    @EventHandler(priority = EventPriority.LOW)
    public void onDeath(PlayerDeathEvent event) {
        if (visited(event.getPlayer()).isPresent()) {
            event.setKeepInventory(true);
            event.getDrops().clear();
            event.setKeepLevel(true);
            event.setDroppedExp(0);
        }
    }

    /** Around the island and not only on it, because who falls may be beyond its border. */
    private Optional<Island> visited(Player player) {
        Location place = player.getLocation();

        return place.getWorld().equals(world)
                ? islands.around(place.getBlockX(), place.getBlockZ())
                        .filter(island -> !island.has(player.getUniqueId()))
                : Optional.empty();
    }
}
