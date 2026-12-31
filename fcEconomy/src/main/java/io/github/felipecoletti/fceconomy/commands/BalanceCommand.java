package io.github.felipecoletti.fceconomy.commands;

import io.github.felipecoletti.fceconomy.Currency;
import io.github.felipecoletti.fceconomy.domain.Bank;
import io.github.felipecoletti.fceconomy.domain.Money;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;

/** {@code /money [player]}. */
public final class BalanceCommand implements CommandExecutor {
    private final Bank bank;
    private final Messages messages;
    private final Currency currency;

    public BalanceCommand(Bank bank, Messages messages, Currency currency) {
        this.bank = bank;
        this.messages = messages;
        this.currency = currency;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length > 1) {
            return false;
        }

        if (arguments.length == 1) {
            showOther(sender, arguments[0]);
        } else if (sender instanceof Player player) {
            Money balance = bank.balance(player.getUniqueId()).orElse(Money.ZERO);
            messages.send(sender, "balance", currency.value(balance));
        } else {
            messages.send(sender, "only-players");
        }

        return true;
    }

    private void showOther(CommandSender sender, String name) {
        if (!sender.hasPermission("fceconomy.balance.others")) {
            sender.sendMessage(sender.getServer().permissionMessage());
            return;
        }

        Optional<Money> balance = bank.findByName(name).flatMap(bank::balance);

        if (balance.isEmpty()) {
            messages.send(sender, "unknown-player", Messages.value("player", name));
            return;
        }

        messages.send(sender, "balance-other", Messages.value("player", name), currency.value(balance.get()));
    }
}
