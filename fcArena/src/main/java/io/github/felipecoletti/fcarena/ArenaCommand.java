package io.github.felipecoletti.fcarena;

import io.github.felipecoletti.fcarena.domain.Arena;
import io.github.felipecoletti.fcarena.domain.Arenas;
import io.github.felipecoletti.fcarena.domain.Matches;
import io.github.felipecoletti.fcarena.domain.Outcome;
import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.places.Places;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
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

/** {@code /arena} and what comes after it. Alone, it shows the arenas. */
final class ArenaCommand implements TabExecutor {
    /** No arena can have one of these names. */
    static final List<String> ACTIONS = List.of("accept", "invite", "reload");

    private static final String STAFF = "fcarena.admin";

    private final Server server;
    private final Supplier<Arenas> arenas;
    private final Rules rules;
    private final Matches matches;
    private final Duels duels;
    private final Messages messages;
    private final Consumer<CommandSender> reload;

    ArenaCommand(Server server, Supplier<Arenas> arenas, Rules rules, Matches matches, Duels duels,
                 Messages messages, Consumer<CommandSender> reload) {
        this.server = server;
        this.arenas = arenas;
        this.rules = rules;
        this.matches = matches;
        this.duels = duels;
        this.messages = messages;
        this.reload = reload;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length == 0) {
            list(sender);
            return true;
        }

        if (arguments.length == 1 && arguments[0].equals("reload") && sender.hasPermission(STAFF)) {
            reload.accept(sender);
            return true;
        }

        if (!(sender instanceof Player player)) {
            messages.send(sender, "only-players");
            return true;
        }

        if (arguments.length == 1 && !ACTIONS.contains(arguments[0])) {
            go(player, arguments[0]);
        } else if (arguments.length == 3 && arguments[0].equals("invite")) {
            invite(player, arguments[1], arguments[2]);
        } else if (arguments.length == 2 && arguments[0].equals("accept")) {
            accept(player, arguments[1]);
        } else {
            return false;
        }

        return true;
    }

    private void list(CommandSender sender) {
        List<Arena> all = arenas.get().all();
        messages.send(sender, all.isEmpty() ? "no-arenas" : "list-title");
        all.forEach(arena -> messages.send(sender, arena.byInvitation() ? "list-invitation" : "list-public",
                Messages.value("arena", arena.name())));
    }

    private void go(Player player, String name) {
        Optional<Arena> arena = arenas.get().find(name);

        if (arena.isEmpty()) {
            messages.send(player, "unknown-arena", Messages.value("arena", name));
            return;
        }

        TagResolver value = Messages.value("arena", arena.get().name());

        if (arena.get().byInvitation()) {
            messages.send(player, "by-invitation", value);
            return;
        }

        Optional<Location> arrival = Places.locate(arena.get().arrival(), server);

        if (arrival.isEmpty()) {
            messages.send(player, "failed");
            return;
        }

        player.teleportAsync(arrival.get())
                .thenAccept(arrived -> messages.send(player, arrived ? "arrived" : "failed", value));
    }

    private void invite(Player host, String guestName, String arenaName) {
        Player guest = server.getPlayerExact(guestName);
        Optional<Arena> arena = arenas.get().find(arenaName);

        if (guest == null) {
            messages.send(host, "not-online", Messages.value("player", guestName));
            return;
        }

        if (arena.isEmpty()) {
            messages.send(host, "unknown-arena", Messages.value("arena", arenaName));
            return;
        }

        TagResolver value = Messages.value("arena", arena.get().name());

        if (!arena.get().byInvitation()) {
            messages.send(host, "is-public", value);
            return;
        }

        Outcome outcome = matches.invite(host.getUniqueId(), guest.getUniqueId(), arena.get());

        if (outcome != Outcome.DONE) {
            fail(host, outcome, guestName);
            return;
        }

        messages.send(host, "invited", value, Messages.value("player", guest.getName()));
        messages.send(guest, "invitation", value, Messages.value("player", host.getName()));
    }

    private void accept(Player guest, String hostName) {
        Player host = server.getPlayerExact(hostName);

        if (host == null) {
            fail(guest, Outcome.NOT_INVITED, hostName);
            return;
        }

        // Otherwise, accepting would be a way out of a fight in a public arena.
        Outcome outcome = rules.isFighting(host) || rules.isFighting(guest)
                ? Outcome.BUSY
                : matches.accept(guest.getUniqueId(), host.getUniqueId());

        if (outcome == Outcome.DONE) {
            duels.prepare(matches.of(guest.getUniqueId()).orElseThrow(), host, guest);
        } else {
            fail(guest, outcome, hostName);
        }
    }

    private void fail(Player player, Outcome outcome, String name) {
        String message = switch (outcome) {
            case SELF -> "yourself";
            case BUSY -> "busy";
            case NOT_INVITED -> "not-invited";
            case TAKEN -> "taken";
            case DONE -> throw new IllegalArgumentException("Not a failure");
        };

        messages.send(player, message, Messages.value("player", name));
    }

    /** Null, for the player's place, makes the server suggest the players online. */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        boolean invites = arguments[0].equals("invite");

        if (arguments.length == 2 && (invites || arguments[0].equals("accept"))) {
            return null;
        }

        Stream<String> options = switch (arguments.length) {
            case 1 -> Stream.concat(names(false),
                    ACTIONS.stream().filter(action -> !action.equals("reload") || sender.hasPermission(STAFF)));
            case 3 -> invites ? names(true) : Stream.empty();
            default -> Stream.empty();
        };

        return options.filter(option -> option.startsWith(arguments[arguments.length - 1])).toList();
    }

    private Stream<String> names(boolean byInvitation) {
        return arenas.get().all().stream().filter(arena -> arena.byInvitation() == byInvitation).map(Arena::name);
    }
}
