package io.github.felipecoletti.fcfly;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Objects;

/** {@code /fly}. */
final class FlyCommand implements TabExecutor {
    private final ConfigurationSection config;

    FlyCommand(ConfigurationSection config) {
        this.config = config;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length != 0) {
            return false;
        }

        if (!(sender instanceof Player player)) {
            send(sender, "only-players");
        } else if (player.getAllowFlight()) {
            // Also ends a flight in progress.
            player.setAllowFlight(false);
            send(player, "disabled");
        } else {
            player.setAllowFlight(true);
            send(player, "enabled");
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return List.of();
    }

    // Not the messages library: it needs MiniMessage, which Spigot doesn't have.
    private void send(CommandSender receiver, String key) {
        String text = Objects.requireNonNull(config.getString("messages." + key));

        if (!text.isEmpty()) {
            receiver.sendMessage(ChatColor.translateAlternateColorCodes('&', text));
        }
    }
}
