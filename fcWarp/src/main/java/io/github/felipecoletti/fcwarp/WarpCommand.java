package io.github.felipecoletti.fcwarp;

import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.places.Place;
import io.github.felipecoletti.libraries.places.Places;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** {@code /warp}: alone, it shows the warps; with a name, it takes the player there. */
final class WarpCommand implements TabExecutor {
    private final Warps warps;
    private final Access access;
    private final Messages messages;

    WarpCommand(Warps warps, Access access, Messages messages) {
        this.warps = warps;
        this.access = access;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length > 1) {
            return false;
        }

        if (arguments.length == 0) {
            list(sender);
        } else if (sender instanceof Player player) {
            go(player, arguments[0].toLowerCase(Locale.ROOT));
        } else {
            messages.send(sender, "only-players");
        }

        return true;
    }

    private void list(CommandSender sender) {
        List<String> open = open(sender);

        if (open.isEmpty()) {
            messages.send(sender, "no-warps");
        } else {
            messages.send(sender, "list", Messages.value("warps", String.join(", ", open)));
        }
    }

    private void go(Player player, String name) {
        TagResolver warp = Messages.value("warp", name);
        Optional<Place> place = warps.find(name);

        if (place.isEmpty()) {
            messages.send(player, "unknown-warp", warp);
            return;
        }

        if (!access.mayUse(player, name)) {
            messages.send(player, "locked", warp);
            return;
        }

        Optional<Location> location = Places.locate(place.get(), player.getServer());

        if (location.isEmpty()) {
            messages.send(player, "failed", warp);
            return;
        }

        player.teleportAsync(location.get())
                .thenAccept(arrived -> messages.send(player, arrived ? "arrived" : "failed", warp));
    }

    private List<String> open(CommandSender sender) {
        return warps.names().stream().filter(name -> access.mayUse(sender, name)).toList();
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return arguments.length == 1
                ? open(sender).stream().filter(name -> name.startsWith(arguments[0].toLowerCase(Locale.ROOT))).toList()
                : List.of();
    }
}
