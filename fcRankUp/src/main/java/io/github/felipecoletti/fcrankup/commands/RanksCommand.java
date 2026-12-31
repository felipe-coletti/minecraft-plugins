package io.github.felipecoletti.fcrankup.commands;

import io.github.felipecoletti.fcrankup.domain.Ladder;
import io.github.felipecoletti.fcrankup.domain.Rank;
import io.github.felipecoletti.fcrankup.integrations.VaultServices;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

/** {@code /ranks}. For a player, it also marks the rank they have. */
public final class RanksCommand implements TabExecutor {
    private final Ladder ladder;
    private final VaultServices vault;
    private final Messages messages;

    public RanksCommand(Ladder ladder, VaultServices vault, Messages messages) {
        this.ladder = ladder;
        this.vault = vault;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length > 0) {
            return false;
        }

        // The console has no rank, so nothing is marked for it.
        String current = sender instanceof Player player
                ? ladder.name(ladder.current(vault.groups(player)))
                : "";

        messages.send(sender, "ranks-title");
        messages.send(sender, current.equals(ladder.start()) ? "ranks-current" : "ranks-start",
                Messages.value("name", ladder.start()));

        for (Rank rank : ladder.ranks()) {
            messages.send(sender, current.equals(rank.name()) ? "ranks-current" : "ranks-line",
                    Messages.value("name", rank.name()),
                    Messages.value("cost", vault.money().format(rank.cost())));
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return List.of();
    }
}
