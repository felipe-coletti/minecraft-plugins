package io.github.felipecoletti.fcskyblock.world;

import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityPlaceEvent;
import org.bukkit.event.hanging.HangingBreakByEntityEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.vehicle.VehicleDamageEvent;

import java.util.List;
import java.util.Optional;

/**
 * Lets only those who share an island change it. In the world of the islands, what is on no island can't be changed
 * by anyone, and nothing built on an island reaches out of it.
 *
 * <p>Players hurting each other is left to the server and to other plugins. Monsters can always be fought.
 */
public final class Protection implements Listener {
    private static final String BYPASS = "fcskyblock.bypass";

    private final String world;
    private final Islands islands;
    private final Messages messages;

    public Protection(String world, Islands islands, Messages messages) {
        this.world = world;
        this.islands = islands;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        guard(event, event.getPlayer(), event.getBlock().getLocation());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        guard(event, event.getPlayer(), event.getBlock().getLocation());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        guardBucket(event);
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        guardBucket(event);
    }

    private void guardBucket(PlayerBucketEvent event) {
        guard(event, event.getPlayer(), event.getBlock().getLocation());
    }

    /** Doors, chests, buttons, crops underfoot and items used on a block. Eating is still allowed. */
    @EventHandler(priority = EventPriority.LOW)
    public void onInteract(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();

        if (block == null || mayChange(event.getPlayer(), block.getLocation())) {
            return;
        }

        event.setUseInteractedBlock(Event.Result.DENY);

        if (event.getItem() == null || !event.getItem().getType().isEdible()) {
            event.setUseItemInHand(Event.Result.DENY);
        }

        // Not when stepping on something, which would repeat it at every step.
        if (event.getAction() != Action.PHYSICAL) {
            messages.send(event.getPlayer(), "protected");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        guard(event, event.getPlayer(), event.getRightClicked().getLocation());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onInteractAtEntity(PlayerInteractAtEntityEvent event) {
        guard(event, event.getPlayer(), event.getRightClicked().getLocation());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onArmorStand(PlayerArmorStandManipulateEvent event) {
        guard(event, event.getPlayer(), event.getRightClicked().getLocation());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlaceEntity(EntityPlaceEvent event) {
        guard(event, event.getPlayer(), event.getEntity().getLocation());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onHang(HangingPlaceEvent event) {
        guard(event, event.getPlayer(), event.getEntity().getLocation());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onUnhang(HangingBreakByEntityEvent event) {
        guard(event, responsible(event.getRemover()), event.getEntity().getLocation());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Player) && !(event.getEntity() instanceof Enemy)) {
            guard(event, responsible(event.getDamager()), event.getEntity().getLocation());
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onVehicleDamage(VehicleDamageEvent event) {
        guard(event, responsible(event.getAttacker()), event.getVehicle().getLocation());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (event.getState() == PlayerFishEvent.State.CAUGHT_ENTITY && event.getCaught() != null) {
            guard(event, event.getPlayer(), event.getCaught().getLocation());
        }
    }

    /** Without a message, because walking over an item is enough to cause it. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPickUp(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && !mayChange(player, event.getItem().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        Player player = event.getPlayer() != null ? event.getPlayer() : responsible(event.getIgnitingEntity());
        guard(event, player, event.getBlock().getLocation());
    }

    /** Arrows that light TNT or break blocks, and sand that falls where it was not dropped. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        Entity entity = event.getEntity();
        guard(event, responsible(entity), event.getBlock().getLocation());

        if (leavesIsland(entity.getOrigin(), event.getBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onExplode(EntityExplodeEvent event) {
        Location origin = event.getEntity().getOrigin();
        event.blockList().removeIf(block -> leavesIsland(origin, block));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        Location origin = event.getBlock().getLocation();
        event.blockList().removeIf(block -> leavesIsland(origin, block));
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onFlow(BlockFromToEvent event) {
        if (leavesIsland(event.getBlock().getLocation(), event.getToBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        guardPiston(event, event.getBlock(), event.getBlocks(), event.getDirection());
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        guardPiston(event, event.getBlock(), event.getBlocks(), event.getDirection());
    }

    private void guardPiston(Cancellable event, Block piston, List<Block> moved, BlockFace direction) {
        Location origin = piston.getLocation();

        if (leavesIsland(origin, piston.getRelative(direction)) || moved.stream().anyMatch(block ->
                leavesIsland(origin, block) || leavesIsland(origin, block.getRelative(direction)))) {
            event.setCancelled(true);
        }
    }

    private void guard(Cancellable event, Player player, Location place) {
        if (player != null && !mayChange(player, place)) {
            event.setCancelled(true);
            messages.send(player, "protected");
        }
    }

    private boolean mayChange(Player player, Location place) {
        return !isHere(place)
                || island(place).filter(island -> island.has(player.getUniqueId())).isPresent()
                || player.hasPermission(BYPASS);
    }

    private boolean leavesIsland(Location origin, Block block) {
        return origin != null && isHere(origin) && !island(origin).equals(island(block.getLocation()));
    }

    private boolean isHere(Location place) {
        return place.getWorld().getName().equals(world);
    }

    private Optional<Island> island(Location place) {
        return islands.at(place.getBlockX(), place.getBlockZ());
    }

    /** The player behind an entity: themselves or who shot it. Null when there is none. */
    private static Player responsible(Entity entity) {
        if (entity instanceof Projectile projectile && projectile.getShooter() instanceof Player shooter) {
            return shooter;
        }

        return entity instanceof Player player ? player : null;
    }
}
