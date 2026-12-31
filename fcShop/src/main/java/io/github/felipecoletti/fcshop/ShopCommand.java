package io.github.felipecoletti.fcshop;

import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** {@code /shop} opens the shop and {@code /shop reload} reads its prices again. */
final class ShopCommand implements TabExecutor {
    private static final String ADMIN = "fcshop.admin";

    private final Server server;
    private final Trades trades;
    private final Supplier<Optional<String>> reload;
    private final Messages messages;

    /** {@code reload} reads the prices again and answers what is wrong with them, if anything. */
    ShopCommand(Server server, Trades trades, Supplier<Optional<String>> reload, Messages messages) {
        this.server = server;
        this.trades = trades;
        this.reload = reload;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length == 1 && arguments[0].equals("reload") && sender.hasPermission(ADMIN)) {
            reload.get().ifPresentOrElse(
                    problem -> messages.send(sender, "reload-failed", Messages.value("problem", problem)),
                    () -> messages.send(sender, "reloaded"));
        } else if (arguments.length > 0) {
            return false;
        } else if (sender instanceof Player player) {
            player.openInventory(new Menu(server, player, trades, messages, 0).getInventory());
        } else {
            messages.send(sender, "only-players");
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return arguments.length == 1 && sender.hasPermission(ADMIN) && "reload".startsWith(arguments[0])
                ? List.of("reload") : List.of();
    }
}
