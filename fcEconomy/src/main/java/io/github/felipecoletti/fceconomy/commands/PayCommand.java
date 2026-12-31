package io.github.felipecoletti.fceconomy.commands;

import io.github.felipecoletti.fceconomy.Currency;
import io.github.felipecoletti.fceconomy.domain.Bank;
import io.github.felipecoletti.fceconomy.domain.Money;
import io.github.felipecoletti.fceconomy.domain.Outcome;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

/** {@code /pay <player> <amount>}. The payee may be offline. */
public final class PayCommand implements CommandExecutor {
    private final Bank bank;
    private final Messages messages;
    private final Currency currency;

    public PayCommand(Bank bank, Messages messages, Currency currency) {
        this.bank = bank;
        this.messages = messages;
        this.currency = currency;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length != 2) {
            return false;
        }

        if (!(sender instanceof Player payer)) {
            messages.send(sender, "only-players");
            return true;
        }

        String name = arguments[0];
        Optional<UUID> payee = bank.findByName(name);
        Optional<Money> amount = Money.parse(arguments[1]).filter(money -> !money.isZero());

        if (payee.isEmpty()) {
            messages.send(payer, "unknown-player", Messages.value("player", name));
        } else if (amount.isEmpty()) {
            messages.send(payer, "invalid-amount", Messages.value("input", arguments[1]));
        } else {
            pay(payer, payee.get(), name, amount.get());
        }

        return true;
    }

    private void pay(Player payer, UUID payee, String payeeName, Money amount) {
        Outcome outcome = bank.transfer(payer.getUniqueId(), payee, amount);

        if (outcome != Outcome.DONE) {
            Failures.send(messages, payer, outcome, payeeName);
            return;
        }

        messages.send(payer, "paid", currency.value(amount), Messages.value("player", payeeName));
        Player online = payer.getServer().getPlayer(payee);

        if (online != null) {
            messages.send(online, "received", currency.value(amount), Messages.value("player", payer.getName()));
        }
    }
}
