package io.github.felipecoletti.fcrankup.commands;

import io.github.felipecoletti.fcrankup.domain.Ladder;
import io.github.felipecoletti.fcrankup.domain.Promotion;
import io.github.felipecoletti.fcrankup.domain.Rank;
import io.github.felipecoletti.fcrankup.integrations.VaultServices;
import io.github.felipecoletti.libraries.messages.Messages;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;

/** {@code /rankup}. */
public final class RankUpCommand implements TabExecutor {
    private final Ladder ladder;
    private final VaultServices vault;
    private final Messages messages;

    public RankUpCommand(Ladder ladder, VaultServices vault, Messages messages) {
        this.ladder = ladder;
        this.vault = vault;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length > 0) {
            return false;
        }

        if (!(sender instanceof Player player)) {
            messages.send(sender, "only-players");
            return true;
        }

        switch (Promotion.attempt(ladder, vault.money().wallet(player), vault.groups(player))) {
            case Promotion.Promoted(Rank rank) -> {
                messages.send(player, "promoted", rankName(rank));
                messages.send(Audience.audience(player.getServer().getOnlinePlayers()), "announcement",
                        Messages.value("player", player.getName()), rankName(rank));
            }
            case Promotion.LastRank() -> messages.send(player, "last-rank");
            case Promotion.CannotAfford(Rank rank) -> messages.send(player, "cannot-afford",
                    rankName(rank), cost(rank),
                    Messages.value("balance", vault.money().format(vault.money().balance(player))));
            case Promotion.Failed ignored -> messages.send(player, "failed");
            case Promotion.NotRefunded(Rank rank) -> messages.send(player, "not-refunded", cost(rank));
        }

        return true;
    }

    private static TagResolver rankName(Rank rank) {
        return Messages.value("rank", rank.name());
    }

    private TagResolver cost(Rank rank) {
        return Messages.value("cost", vault.money().format(rank.cost()));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return List.of();
    }
}
