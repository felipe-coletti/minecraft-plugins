package io.github.felipecoletti.libraries.mines;

import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.block.Block;
import org.bukkit.entity.FallingBlock;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockIgniteEvent;
import org.bukkit.event.block.BlockIgniteEvent.IgniteCause;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;

import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

/** Lets only who may use a mine break its blocks and only the staff change anything else in it. */
public final class MineGuard<M extends Mine> implements Listener {
    private static final Set<IgniteCause> FROM_MONSTERS = Set.of(IgniteCause.FIREBALL, IgniteCause.EXPLOSION);

    private final Supplier<Mines<M>> mines;
    private final Access access;
    private final Kind<M> kind;
    private final Messages messages;

    public MineGuard(Supplier<Mines<M>> mines, Access access, Kind<M> kind, Messages messages) {
        this.mines = mines;
        this.access = access;
        this.kind = kind;
        this.messages = messages;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        mine(event.getBlock())
                .flatMap(mine -> access.mayUse(player, mine)
                        ? kind.refusal(player, event.getBlock(), mine)
                        : Optional.of("locked"))
                .ifPresent(message -> refuse(event, player, message));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBroken(BlockBreakEvent event) {
        mine(event.getBlock()).ifPresent(mine -> kind.broken(event.getPlayer(), event.getBlock(), mine));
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

    /** What a blaze or a ghast throws. */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onIgnite(BlockIgniteEvent event) {
        if (FROM_MONSTERS.contains(event.getCause()) && mine(event.getBlock()).isPresent()) {
            event.setCancelled(true);
        }
    }

    private void guard(Cancellable event, Player player, Block block) {
        if (mine(block).isPresent() && !access.mayBuild(player)) {
            refuse(event, player, "no-building");
        }
    }

    private void refuse(Cancellable event, Player player, String message) {
        event.setCancelled(true);
        messages.send(player, message);
    }

    private Optional<M> mine(Block block) {
        return mines.get().at(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }
}
