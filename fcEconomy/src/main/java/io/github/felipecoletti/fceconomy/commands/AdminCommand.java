package io.github.felipecoletti.fceconomy.commands;

import io.github.felipecoletti.fceconomy.Currency;
import io.github.felipecoletti.fceconomy.domain.Bank;
import io.github.felipecoletti.fceconomy.domain.Money;
import io.github.felipecoletti.fceconomy.domain.Outcome;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** {@code /eco <give|take|set> <player> <amount>}. */
public final class AdminCommand implements TabExecutor {
    private static final List<String> ACTIONS = List.of("give", "take", "set");

    private final Bank bank;
    private final Messages messages;
    private final Currency currency;

    public AdminCommand(Bank bank, Messages messages, Currency currency) {
        this.bank = bank;
        this.messages = messages;
        this.currency = currency;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length != 3 || !ACTIONS.contains(arguments[0])) {
            return false;
        }

        String name = arguments[1];
        Optional<UUID> player = bank.findByName(name);
        Optional<Money> amount = Money.parse(arguments[2]);

        if (player.isEmpty()) {
            messages.send(sender, "unknown-player", Messages.value("player", name));
        } else if (amount.isEmpty()) {
            messages.send(sender, "invalid-amount", Messages.value("input", arguments[2]));
        } else {
            change(sender, arguments[0], player.get(), name, amount.get());
        }

        return true;
    }

    private void change(CommandSender sender, String action, UUID player, String name, Money amount) {
        Outcome outcome = switch (action) {
            case "give" -> bank.deposit(player, amount);
            case "take" -> bank.withdraw(player, amount);
            case "set" -> bank.set(player, amount);
            default -> throw new IllegalArgumentException("Unknown action " + action);
        };

        if (outcome != Outcome.DONE) {
            Failures.send(messages, sender, outcome, name);
            return;
        }

        Money balance = bank.balance(player).orElseThrow();
        messages.send(sender, "changed", Messages.value("player", name), currency.value(balance));
    }

    /** Null, for the player's place, makes the server suggest the players online. */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return switch (arguments.length) {
            case 1 -> ACTIONS.stream().filter(action -> action.startsWith(arguments[0])).toList();
            case 2 -> null;
            default -> List.of();
        };
    }
}
