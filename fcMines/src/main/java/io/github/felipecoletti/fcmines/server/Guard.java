package io.github.felipecoletti.fcmines.server;

import io.github.felipecoletti.fcmines.domain.Mine;
import io.github.felipecoletti.fcmines.domain.Refills;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;

import java.util.Optional;
import java.util.function.BiConsumer;

/** Lets only who may use a mine break its blocks and only the staff put something in it. */
public final class Guard implements Listener {
    private static final String BUILD = "fcmines.build";

    private final Refills refills;
    private final BiConsumer<Player, String> refused;

    /** {@code refused} is told of the player and the key of the message that says why. */
    public Guard(Refills refills, BiConsumer<Player, String> refused) {
        this.refills = refills;
        this.refused = refused;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        if (mine(event.getBlock()).filter(mine -> !Access.has(event.getPlayer(), mine)).isPresent()) {
            refuse(event, event.getPlayer(), "locked");
        }
    }

    // Counts only once no other plugin can refuse it anymore.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBroken(BlockBreakEvent event) {
        mine(event.getBlock()).ifPresent(refills::blockBroken);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        guard(event, event.getPlayer(), event.getBlock());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPour(PlayerBucketEmptyEvent event) {
        guard(event, event.getPlayer(), event.getBlock());
    }

    private void guard(Cancellable event, Player player, Block block) {
        if (mine(block).isPresent() && !player.hasPermission(BUILD)) {
            refuse(event, player, "no-building");
        }
    }

    private void refuse(Cancellable event, Player player, String message) {
        event.setCancelled(true);
        refused.accept(player, message);
    }

    private Optional<Mine> mine(Block block) {
        return refills.mines().at(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }
}
