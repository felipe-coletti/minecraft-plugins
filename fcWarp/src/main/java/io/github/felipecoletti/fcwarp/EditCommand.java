package io.github.felipecoletti.fcwarp;

import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.places.Places;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;

/** {@code /setwarp} and {@code /delwarp}, for the staff. */
final class EditCommand implements TabExecutor {
    private static final String SET = "setwarp";

    private final Warps warps;
    private final Access access;
    private final Messages messages;

    EditCommand(Warps warps, Access access, Messages messages) {
        this.warps = warps;
        this.access = access;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length != 1) {
            return false;
        }

        String name = arguments[0].toLowerCase(Locale.ROOT);

        try {
            if (!command.getName().equals(SET)) {
                delete(sender, name);
            } else if (sender instanceof Player player) {
                set(player, name);
            } else {
                messages.send(sender, "only-players");
            }
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }

        return true;
    }

    private void set(Player player, String name) throws IOException {
        TagResolver warp = Messages.value("warp", name);

        if (!Warps.isName(name)) {
            messages.send(player, "invalid-name", warp);
            return;
        }

        warps.set(name, Places.of(player.getLocation()));
        access.declare(name);
        messages.send(player, "set", warp);
    }

    private void delete(CommandSender sender, String name) throws IOException {
        boolean deleted = warps.delete(name);

        if (deleted) {
            access.forget(name);
        }

        messages.send(sender, deleted ? "deleted" : "unknown-warp", Messages.value("warp", name));
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return arguments.length == 1
                ? warps.names().stream().filter(name -> name.startsWith(arguments[0].toLowerCase(Locale.ROOT))).toList()
                : List.of();
    }
}
