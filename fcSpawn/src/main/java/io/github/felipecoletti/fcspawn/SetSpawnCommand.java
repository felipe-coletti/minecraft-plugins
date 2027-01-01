package io.github.felipecoletti.fcspawn;

import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.places.Places;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

/** {@code /setspawn}: the spawn becomes where the player is, looking where they look. */
final class SetSpawnCommand implements TabExecutor {
    private final SpawnFile file;
    private final Messages messages;

    SetSpawnCommand(SpawnFile file, Messages messages) {
        this.file = file;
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

        try {
            file.set(Places.of(player.getLocation()));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }

        messages.send(player, "set");

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return List.of();
    }
}
