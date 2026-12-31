package io.github.felipecoletti.fcshop;

import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

/** {@code /sell <hand|all>}. */
final class SellCommand implements TabExecutor {
    private static final List<String> WHAT = List.of("hand", "all");

    private final Trades trades;
    private final Messages messages;

    SellCommand(Trades trades, Messages messages) {
        this.trades = trades;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length != 1 || !WHAT.contains(arguments[0])) {
            return false;
        }

        if (!(sender instanceof Player player)) {
            messages.send(sender, "only-players");
        } else if (arguments[0].equals("hand")) {
            trades.sellHand(player);
        } else {
            trades.sellAll(player);
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return arguments.length == 1 ? WHAT.stream().filter(what -> what.startsWith(arguments[0])).toList() : List.of();
    }
}
