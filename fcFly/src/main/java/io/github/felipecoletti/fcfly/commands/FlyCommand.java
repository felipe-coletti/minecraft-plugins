package io.github.felipecoletti.fcfly.commands;

import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.checkerframework.checker.nullness.qual.NonNull;

public class FlyCommand implements CommandExecutor {
    public boolean onCommand(@NonNull CommandSender sender, @NonNull Command command, @NonNull String s, String @NonNull [] strings) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("Only players can use this command");

            return true;
        }

        if (!(player.hasPermission("fcfly.fly"))) {
            player.sendMessage("You don't have permission to use this command");

            return true;
        }

        if (player.getAllowFlight()) {
            player.setAllowFlight(false);
            player.setFlying(false);
            player.sendMessage(ChatColor.RED + "Flight disabled");
        } else {
            player.setAllowFlight(true);
            player.sendMessage(ChatColor.GREEN + "Flight enabled");
        }

        return true;
    }
}