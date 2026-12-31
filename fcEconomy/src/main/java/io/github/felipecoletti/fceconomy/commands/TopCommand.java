package io.github.felipecoletti.fceconomy.commands;

import io.github.felipecoletti.fceconomy.Currency;
import io.github.felipecoletti.fceconomy.domain.Bank;
import io.github.felipecoletti.fceconomy.domain.RankedAccount;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;

import java.util.List;

/** {@code /baltop}. */
public final class TopCommand implements CommandExecutor {
    private final Bank bank;
    private final Messages messages;
    private final Currency currency;
    private final int size;

    public TopCommand(Bank bank, Messages messages, Currency currency, int size) {
        this.bank = bank;
        this.messages = messages;
        this.currency = currency;
        this.size = size;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        List<RankedAccount> accounts = bank.richest(size);

        if (accounts.isEmpty()) {
            messages.send(sender, "top-empty");
            return true;
        }

        messages.send(sender, "top-title");

        for (int index = 0; index < accounts.size(); index++) {
            RankedAccount account = accounts.get(index);
            messages.send(sender, "top-line",
                    Messages.value("position", Integer.toString(index + 1)),
                    Messages.value("player", account.name()),
                    currency.value(account.balance()));
        }

        return true;
    }
}
