package io.github.felipecoletti.fcmines.server;

import io.github.felipecoletti.fcmines.domain.ClassicMine;
import io.github.felipecoletti.fcmines.domain.Mine;
import io.github.felipecoletti.fcmines.domain.NaturalMine;
import io.github.felipecoletti.fcmines.domain.Refills;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;

import java.util.Optional;
import java.util.function.BiConsumer;

/**
 * Lets only who may use a mine break its blocks and only the staff change anything else in it.
 *
 * <p>The staff builds a natural mine in creative mode, where nothing comes back. In the others they mine like everyone.
 */
public final class Guard implements Listener {
    private static final String BUILD = "fcmines.build";

    private final Refills refills;
    private final Restorer restorer;
    private final BiConsumer<Player, String> refused;

    /** {@code refused} is told of the player and the key of the message that says why. */
    public Guard(Refills refills, Restorer restorer, BiConsumer<Player, String> refused) {
        this.refills = refills;
        this.restorer = restorer;
        this.refused = refused;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Block block = event.getBlock();
        mine(block).ifPresent(mine -> {
            if (!Access.has(player, mine)) {
                refuse(event, player, "locked");
            } else if (mine instanceof NaturalMine natural && !isBuilding(player) && !isOre(block, natural)) {
                refuse(event, player, "scenery");
            }
        });
    }

    // Counts only once no other plugin can refuse it anymore.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBroken(BlockBreakEvent event) {
        Block block = event.getBlock();
        mine(block).ifPresent(mine -> {
            switch (mine) {
                case ClassicMine classic -> refills.blockBroken(classic);
                case NaturalMine natural when isBuilding(event.getPlayer()) -> restorer.changed(block);
                case NaturalMine natural -> restorer.mined(block, natural);
            }
        });
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        guard(event, event.getPlayer(), event.getBlock());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPour(PlayerBucketEmptyEvent event) {
        guard(event, event.getPlayer(), event.getBlock());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onScoop(PlayerBucketFillEvent event) {
        guard(event, event.getPlayer(), event.getBlock());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onExplosion(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> mine(block).isPresent());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onExplosion(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> mine(block).isPresent());
    }

    // Such as an enderman, which takes blocks away. Sand that falls is not one of them.
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        if (!(event.getEntity() instanceof FallingBlock) && mine(event.getBlock()).isPresent()) {
            event.setCancelled(true);
        }
    }

    private static boolean isBuilding(Player player) {
        return player.getGameMode() == GameMode.CREATIVE && player.hasPermission(BUILD);
    }

    private static boolean isOre(Block block, NaturalMine mine) {
        return mine.ores().contains(block.getType().getKey().getKey());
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
