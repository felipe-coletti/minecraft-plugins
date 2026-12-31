package io.github.felipecoletti.fceconomy;

import io.github.felipecoletti.fceconomy.domain.Bank;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/** Gives every player who joins an account under their current name. */
public final class AccountListener implements Listener {
    private final Bank bank;

    public AccountListener(Bank bank) {
        this.bank = bank;
    }

    // First of all, so the account exists when other plugins react to the same event.
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        register(event.getPlayer());
    }

    public void register(Player player) {
        bank.open(player.getUniqueId());
        bank.rename(player.getUniqueId(), player.getName());
    }
}
