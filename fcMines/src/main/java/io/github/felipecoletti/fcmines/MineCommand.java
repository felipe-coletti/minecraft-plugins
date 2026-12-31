package io.github.felipecoletti.fcmines;

import io.github.felipecoletti.fcmines.domain.Area;
import io.github.felipecoletti.fcmines.domain.ClassicMine;
import io.github.felipecoletti.fcmines.domain.Mine;
import io.github.felipecoletti.fcmines.domain.NaturalMine;
import io.github.felipecoletti.fcmines.domain.Refills;
import io.github.felipecoletti.fcmines.domain.RestingOres;
import io.github.felipecoletti.fcmines.server.Access;
import io.github.felipecoletti.fcmines.server.Filler;
import io.github.felipecoletti.libraries.messages.Messages;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** {@code /mine} lists the mines and {@code /mine <name>} goes to one. The staff also fills and reads them again. */
final class MineCommand implements TabExecutor {
    /** Not names of mines, because the command couldn't tell them apart. */
    static final List<String> ACTIONS = List.of("refill", "reload");

    private static final String ADMIN = "fcmines.admin";

    private final Server server;
    private final Refills refills;
    private final RestingOres resting;
    private final Filler filler;
    private final Supplier<Optional<String>> reload;
    private final Messages messages;

    /** {@code reload} reads the mines again and answers what is wrong with them, if anything. */
    MineCommand(Server server, Refills refills, RestingOres resting, Filler filler,
            Supplier<Optional<String>> reload, Messages messages) {
        this.server = server;
        this.refills = refills;
        this.resting = resting;
        this.filler = filler;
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

        if (onStaff && !sender.hasPermission(ADMIN)) {
            return false;
        }

        if (arguments[0].equals("reload") && arguments.length == 1) {
            reload.get().ifPresentOrElse(
                    problem -> messages.send(sender, "reload-failed", Messages.value("problem", problem)),
                    () -> messages.send(sender, "reloaded"));
        } else if (arguments[0].equals("refill") && arguments.length == 2) {
            withMine(sender, arguments[1], mine -> refill(sender, mine, false));
        } else if (arguments[0].equals("refill") && arguments.length == 3 && arguments[2].equals("confirm")) {
            withMine(sender, arguments[1], mine -> refill(sender, mine, true));
        } else if (!onStaff && arguments.length == 1) {
            withMine(sender, arguments[0], mine -> go(sender, mine));
        } else {
            return false;
        }

        return true;
    }

    private void withMine(CommandSender sender, String name, Consumer<Mine> action) {
        refills.mines().find(name).ifPresentOrElse(action,
                () -> messages.send(sender, "unknown-mine", Messages.value("mine", name)));
    }

    private void list(CommandSender sender) {
        List<Mine> mines = refills.mines().all();
        messages.send(sender, mines.isEmpty() ? "no-mines" : "list-title");
        mines.forEach(mine -> list(sender, mine));
    }

    private void list(CommandSender sender, Mine mine) {
        TagResolver name = Messages.value("mine", mine.name());

        if (!Access.has(sender, mine)) {
            messages.send(sender, "list-locked", name);
            return;
        }

        switch (mine) {
            case ClassicMine classic -> messages.send(sender, "list-classic", name,
                    Messages.value("left", String.valueOf(refills.percentLeft(classic))),
                    Messages.value("time", TimeText.of(refills.timeLeft(classic))));
            case NaturalMine natural -> messages.send(sender, "list-natural", name,
                    Messages.value("time", TimeText.of(natural.after())));
        }
    }

    private void go(CommandSender sender, Mine mine) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "only-players");
            return;
        }

        World world = server.getWorld(mine.area().world());

        if (!Access.has(player, mine)) {
            messages.send(player, "locked", Messages.value("mine", mine.name()));
        } else if (world == null) {
            messages.send(player, "failed");
        } else {
            player.teleportAsync(Filler.location(mine, world)).thenAccept(arrived ->
                    messages.send(player, arrived ? "arrived" : "failed", Messages.value("mine", mine.name())));
        }
    }

    private void refill(CommandSender sender, Mine mine, boolean confirmed) {
        switch (mine) {
            case ClassicMine classic -> fill(sender, classic, confirmed);
            case NaturalMine natural -> {
                resting.hurry(natural.area());
                messages.send(sender, "ores-back", Messages.value("mine", natural.name()));
            }
        }
    }

    private void fill(CommandSender sender, ClassicMine mine, boolean confirmed) {
        Area area = mine.area();

        if (refills.isFilling(mine)) {
            messages.send(sender, "already-filling");
        } else if (!confirmed && !refills.isApproved(mine)) {
            messages.send(sender, "confirm", Messages.value("mine", mine.name()),
                    Messages.value("world", area.world()),
                    Messages.value("from", area.minX() + " " + area.minY() + " " + area.minZ()),
                    Messages.value("to", area.maxX() + " " + area.maxY() + " " + area.maxZ()));
        } else {
            refills.approve(mine);
            messages.send(sender, filler.fill(mine) ? "filling" : "not-filled", Messages.value("mine", mine.name()));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        boolean staff = sender.hasPermission(ADMIN);
        Stream<String> names = refills.mines().all().stream()
                .filter(mine -> staff || Access.has(sender, mine)).map(Mine::name);
        Stream<String> options = switch (arguments.length) {
            case 1 -> Stream.concat(names, staff ? ACTIONS.stream() : Stream.empty());
            case 2 -> staff && arguments[0].equals("refill") ? names : Stream.empty();
            default -> Stream.empty();
        };

        return options.filter(option -> option.startsWith(arguments[arguments.length - 1])).toList();
    }
}
