package io.github.felipecoletti.fcshop;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/** While the shop is open, no item moves: clicks only trade. */
final class MenuListener implements Listener {
    @EventHandler(priority = EventPriority.LOWEST)
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        menu(top).ifPresent(menu -> {
            event.setCancelled(true);

            if (top.equals(event.getClickedInventory())) {
                menu.click(event.getSlot(), event.getClick());
            }
        });
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onDrag(InventoryDragEvent event) {
        menu(event.getView().getTopInventory()).ifPresent(menu -> event.setCancelled(true));
    }

    /** Closes the shop for whoever has it open: its prices are old or nothing would guard its items. */
    static void closeAll(Collection<? extends Player> players) {
        List.copyOf(players).stream()
                .filter(player -> menu(player.getOpenInventory().getTopInventory()).isPresent())
                .forEach(Player::closeInventory);
    }

    private static Optional<Menu> menu(Inventory top) {
        // Null only in the simulated server of the tests, while nothing is open.
        return top != null && top.getHolder() instanceof Menu menu ? Optional.of(menu) : Optional.empty();
    }
}
