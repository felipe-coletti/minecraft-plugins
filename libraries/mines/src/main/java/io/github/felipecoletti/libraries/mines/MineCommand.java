package io.github.felipecoletti.libraries.mines;

import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.places.Places;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

/**
 * The command of a plugin of mines. Alone, it lists them, and with a name it goes to one. The staff also brings their
 * blocks back and reads them again.
 */
public final class MineCommand<M extends Mine> implements TabExecutor {
    /** Not names of mines, because the command couldn't tell them apart. */
    static final List<String> ACTIONS = List.of("refill", "reload");

    private final Server server;
    private final Supplier<Mines<M>> mines;
    private final Access access;
    private final Kind<M> kind;
    private final Supplier<Optional<String>> reload;
    private final Messages messages;

    /** {@code reload} reads the mines again and answers what is wrong with them, if anything. */
    public MineCommand(Server server, Supplier<Mines<M>> mines, Access access, Kind<M> kind,
            Supplier<Optional<String>> reload, Messages messages) {
        this.server = server;
        this.mines = mines;
        this.access = access;
        this.kind = kind;
        this.reload = reload;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length == 0) {
            list(sender);
            return true;
        }

        boolean onStaff = ACTIONS.contains(arguments[0]);

        if (onStaff && !access.isStaff(sender)) {
            return false;
        }

        if (arguments[0].equals("reload") && arguments.length == 1) {
            reload.get().ifPresentOrElse(
                    problem -> messages.send(sender, "reload-failed", Messages.value("problem", problem)),
                    () -> messages.send(sender, "reloaded"));
        } else if (arguments[0].equals("refill") && arguments.length == 2) {
            withMine(sender, arguments[1], mine -> kind.refill(sender, mine, false));
        } else if (arguments[0].equals("refill") && arguments.length == 3 && arguments[2].equals("confirm")) {
            withMine(sender, arguments[1], mine -> kind.refill(sender, mine, true));
        } else if (!onStaff && arguments.length == 1) {
            withMine(sender, arguments[0], mine -> go(sender, mine));
        } else {
            return false;
        }

        return true;
    }

    private void withMine(CommandSender sender, String name, Consumer<M> action) {
        mines.get().find(name).ifPresentOrElse(action,
                () -> messages.send(sender, "unknown-mine", Messages.value("mine", name)));
    }

    private void list(CommandSender sender) {
        List<M> all = mines.get().all();
        messages.send(sender, all.isEmpty() ? "no-mines" : "list-title");

        for (M mine : all) {
            if (access.mayUse(sender, mine)) {
                kind.describe(sender, mine);
            } else {
                messages.send(sender, "list-locked", Messages.value("mine", mine.name()));
            }
        }
    }

    private void go(CommandSender sender, M mine) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "only-players");
            return;
        }

        Optional<Location> arrival = Places.locate(mine.arrival(), server);

        if (!access.mayUse(player, mine)) {
            messages.send(player, "locked", Messages.value("mine", mine.name()));
        } else if (arrival.isEmpty()) {
            messages.send(player, "failed");
        } else {
            player.teleportAsync(arrival.get()).thenAccept(arrived ->
                    messages.send(player, arrived ? "arrived" : "failed", Messages.value("mine", mine.name())));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        boolean staff = access.isStaff(sender);
        Stream<String> names = mines.get().all().stream()
                .filter(mine -> staff || access.mayUse(sender, mine)).map(Mine::name);
        Stream<String> options = switch (arguments.length) {
            case 1 -> Stream.concat(names, staff ? ACTIONS.stream() : Stream.empty());
            case 2 -> staff && arguments[0].equals("refill") ? names : Stream.empty();
            default -> Stream.empty();
        };

        return options.filter(option -> option.startsWith(arguments[arguments.length - 1])).toList();
    }
}
