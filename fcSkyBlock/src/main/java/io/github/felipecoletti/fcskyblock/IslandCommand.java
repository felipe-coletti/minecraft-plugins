package io.github.felipecoletti.fcskyblock;

import io.github.felipecoletti.fcskyblock.domain.Cell;
import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import io.github.felipecoletti.fcskyblock.domain.Outcome;
import io.github.felipecoletti.fcskyblock.world.Travel;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

/** {@code /island} and what comes after it. Alone, it takes the player home. */
public final class IslandCommand implements TabExecutor {
    private static final List<String> ACTIONS = List.of("create", "invite", "accept", "kick", "leave", "buy", "visit",
            "open", "close");
    private static final List<String> ACTIONS_ON_PLAYERS = List.of("invite", "accept", "kick", "visit");

    private final Server server;
    private final Logger logger;
    private final Islands islands;
    private final Consumer<Cell> builder;
    private final Travel travel;
    private final Messages messages;
    private final Purchase purchase;
    private final Visits visits;

    /** {@code builder} builds a new island in its cell. */
    public IslandCommand(Server server, Logger logger, Islands islands, Consumer<Cell> builder, Travel travel,
                         Messages messages, Purchase purchase, Visits visits) {
        this.server = server;
        this.logger = logger;
        this.islands = islands;
        this.builder = builder;
        this.travel = travel;
        this.messages = messages;
        this.purchase = purchase;
        this.visits = visits;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        if (!(sender instanceof Player player)) {
            messages.send(sender, "only-players");
            return true;
        }

        switch (String.join(" ", arguments)) {
            case "" -> goHome(player, "home");
            case "create" -> create(player);
            case "buy" -> purchase.look(player);
            case "buy confirm" -> purchase.confirm(player);
            case "open" -> visits.open(player);
            case "close" -> visits.close(player);
            case "leave" -> leave(player, false);
            case "leave confirm" -> leave(player, true);
            default -> {
                if (arguments.length != 2 || !ACTIONS_ON_PLAYERS.contains(arguments[0])) {
                    return false;
                }

                switch (arguments[0]) {
                    case "invite" -> invite(player, arguments[1]);
                    case "accept" -> accept(player, arguments[1]);
                    case "visit" -> visits.visit(player, arguments[1]);
                    default -> kick(player, arguments[1]);
                }
            }
        }

        return true;
    }

    private void goHome(Player player, String message) {
        Optional<Island> island = islands.of(player.getUniqueId());

        if (island.isEmpty()) {
            messages.send(player, "no-island");
            return;
        }

        travel.to(island.get().cell(), player).whenComplete((arrived, failure) -> {
            if (failure != null) {
                logger.log(Level.SEVERE, "Could not take " + player.getName() + " to their island", failure);
            }

            messages.send(player, Boolean.TRUE.equals(arrived) ? message : "teleport-failed");
        });
    }

    private void create(Player player) {
        UUID id = player.getUniqueId();
        Outcome outcome = islands.create(id);

        if (outcome != Outcome.DONE) {
            fail(player, outcome, player.getName());
            return;
        }

        Island island = islands.of(id).orElseThrow();

        try {
            builder.accept(island.cell());
        } catch (RuntimeException exception) {
            islands.undoCreation(island);
            throw exception;
        }

        goHome(player, "created");
    }

    private void invite(Player player, String name) {
        Player invited = server.getPlayerExact(name);

        if (invited == null) {
            messages.send(player, "not-online", Messages.value("player", name));
            return;
        }

        Outcome outcome = islands.invite(player.getUniqueId(), invited.getUniqueId());

        if (outcome == Outcome.HAS_ISLAND) {
            messages.send(player, "already-has-island", Messages.value("player", invited.getName()));
        } else if (outcome != Outcome.DONE) {
            fail(player, outcome, name);
        } else {
            messages.send(player, "invited", Messages.value("player", invited.getName()));
            messages.send(invited, "invitation", Messages.value("player", player.getName()));
        }
    }

    private void accept(Player player, String name) {
        Player owner = server.getPlayerExact(name);
        Outcome outcome = owner == null
                ? Outcome.NOT_INVITED
                : islands.accept(player.getUniqueId(), owner.getUniqueId());

        if (outcome != Outcome.DONE) {
            fail(player, outcome, name);
            return;
        }

        tellIsland(islands.of(player.getUniqueId()).orElseThrow(), "joined", player.getName());
    }

    private void kick(Player player, String name) {
        Optional<Island> island = islands.of(player.getUniqueId());
        Optional<UUID> member = island.flatMap(shared -> shared.members().stream()
                .filter(id -> name.equalsIgnoreCase(server.getOfflinePlayer(id).getName()))
                .findFirst());

        // Without a match, the player's own id still gives the right reason: no island, not the owner or no member.
        Outcome outcome = islands.kick(player.getUniqueId(), member.orElse(player.getUniqueId()));

        if (outcome != Outcome.DONE) {
            fail(player, outcome, name);
            return;
        }

        tellIsland(island.orElseThrow(), "kicked", name);
    }

    private void leave(Player player, boolean confirmed) {
        UUID id = player.getUniqueId();
        Optional<Island> island = islands.of(id);
        boolean owner = island.filter(own -> own.owner().equals(id)).isPresent();

        if (owner && island.orElseThrow().size() == 1 && !confirmed) {
            messages.send(player, "confirm-abandon");
            return;
        }

        Outcome outcome = islands.leave(id);

        if (outcome != Outcome.DONE) {
            fail(player, outcome, player.getName());
        } else if (owner) {
            messages.send(player, "abandoned");
        } else {
            messages.send(player, "left");
            islands.of(island.orElseThrow().owner())
                    .ifPresent(left -> tellIsland(left, "kicked", player.getName()));
        }
    }

    /** Tells everyone online who shares the island, as it was given. */
    private void tellIsland(Island island, String message, String playerName) {
        server.getOnlinePlayers().stream()
                .filter(online -> island.has(online.getUniqueId()))
                .forEach(online -> messages.send(online, message, Messages.value("player", playerName)));
    }

    private void fail(Player player, Outcome outcome, String name) {
        String message = switch (outcome) {
            case HAS_ISLAND -> "has-island";
            case NO_ISLAND -> "no-island";
            case TOO_SOON -> "too-soon";
            case NOT_OWNER -> "not-owner";
            case FULL -> "full";
            case NOT_INVITED -> "not-invited";
            case NOT_MEMBER -> "not-member";
            case HAS_MEMBERS -> "has-members";
            case DONE, NOTHING_TO_VISIT, CLOSED, NOT_ON_ISLAND, AT_LIMIT, NO_OFFER, CANNOT_AFFORD, PAYMENT_FAILED ->
                    throw new IllegalArgumentException("Not a failure of these: " + outcome);
        };

        messages.send(player, message, Messages.value("player", name),
                Messages.value("time", format(islands.cooldown(player.getUniqueId()))));
    }

    /** Rounded up to the minute, so it never says a time that is already over. */
    static String format(Duration time) {
        Duration rounded = time.plusSeconds(59);

        return rounded.toHours() + "h " + rounded.toMinutesPart() + "min";
    }

    /** Null, for the player's place, makes the server suggest the players online. */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        if (arguments.length == 1) {
            return ACTIONS.stream().filter(action -> action.startsWith(arguments[0])).toList();
        }

        return arguments.length == 2 && ACTIONS_ON_PLAYERS.contains(arguments[0]) ? null : List.of();
    }
}
