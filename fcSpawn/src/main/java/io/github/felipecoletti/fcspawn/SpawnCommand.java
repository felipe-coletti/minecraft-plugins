package io.github.felipecoletti.fcspawn;

import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.places.Place;
import io.github.felipecoletti.libraries.places.Places;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

/** {@code /spawn}. */
final class SpawnCommand implements TabExecutor {
    private final SpawnFile file;
    private final Messages messages;

    SpawnCommand(SpawnFile file, Messages messages) {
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

        Optional<Place> spawn = file.spawn();

        if (spawn.isEmpty()) {
            messages.send(player, "not-set");
            return true;
        }

        Optional<Location> place = Places.locate(spawn.get(), player.getServer());

        if (place.isEmpty()) {
            messages.send(player, "failed");
            return true;
        }

        player.teleportAsync(place.get()).thenAccept(arrived -> messages.send(player, arrived ? "arrived" : "failed"));

        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return List.of();
    }
}
