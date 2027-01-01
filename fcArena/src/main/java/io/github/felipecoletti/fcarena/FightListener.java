package io.github.felipecoletti.fcarena;

import io.github.felipecoletti.fcarena.domain.Combat;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

import java.util.Set;

/** How a fight ends: nobody runs away from one and who dies in an arena may keep everything. */
final class FightListener implements Listener {
    /** What commands cause. Ender pearls are part of the fight. */
    private static final Set<TeleportCause> ESCAPES =
            Set.of(TeleportCause.COMMAND, TeleportCause.PLUGIN, TeleportCause.UNKNOWN);

    private final Rules rules;
    private final Combat combat;
    private final Duels duels;
    private final Messages messages;
    private final boolean keepItems;

    FightListener(Rules rules, Combat combat, Duels duels, Messages messages, boolean keepItems) {
        this.rules = rules;
        this.combat = combat;
        this.duels = duels;
        this.messages = messages;
        this.keepItems = keepItems;
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        if (ESCAPES.contains(event.getCause()) && rules.isFighting(event.getPlayer())) {
            event.setCancelled(true);
            messages.send(event.getPlayer(), "fighting");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();

        if (keepItems && rules.arena(player).isPresent()) {
            event.setKeepInventory(true);
            event.getDrops().clear();
            event.setKeepLevel(true);
            event.setDroppedExp(0);
        }

        combat.forget(player.getUniqueId());
        duels.lose(player);
    }

    /** Who disconnects in a fight dies, or nobody would lose one. */
    @EventHandler(priority = EventPriority.LOW)
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        if (rules.isFighting(player) && !player.isDead()) {
            player.setHealth(0);
        }

        combat.forget(player.getUniqueId());
        duels.lose(player);
    }
}
