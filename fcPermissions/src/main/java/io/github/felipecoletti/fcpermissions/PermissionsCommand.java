package io.github.felipecoletti.fcpermissions;

import io.github.felipecoletti.fcpermissions.domain.Access;
import io.github.felipecoletti.fcpermissions.domain.Assignments;
import io.github.felipecoletti.fcpermissions.domain.Decision;
import io.github.felipecoletti.fcpermissions.domain.Group;
import io.github.felipecoletti.fcpermissions.domain.Outcome;
import io.github.felipecoletti.fcpermissions.domain.PermissionName;
import io.github.felipecoletti.fcpermissions.server.OnlinePlayers;
import io.github.felipecoletti.fcpermissions.server.ServerPermissions;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.Server;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabExecutor;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** {@code /permissions}. Whoever may use it can give themselves anything. */
final class PermissionsCommand implements TabExecutor {
    private static final List<String> ON_GROUPS = List.of("add", "remove");
    private static final List<String> ON_PERMISSIONS = List.of("allow", "deny", "unset", "check");

    private final Server server;
    private final Access access;
    private final OnlinePlayers players;
    private final ServerPermissions permissions;
    private final Supplier<Optional<String>> reload;
    private final Messages messages;

    /** {@code reload} reads the groups again and answers what is wrong with them, if anything. */
    PermissionsCommand(Server server, Access access, OnlinePlayers players, ServerPermissions permissions,
            Supplier<Optional<String>> reload, Messages messages) {
        this.server = server;
        this.access = access;
        this.players = players;
        this.permissions = permissions;
        this.reload = reload;
        this.messages = messages;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] arguments) {
        String action = arguments.length == 0 ? "" : arguments[0];

        if (arguments.length == 1 && action.equals("reload")) {
            reload(sender);
            return true;
        }

        boolean onGroup = arguments.length == 3 && ON_GROUPS.contains(action);
        boolean onPermission = arguments.length == 3 && ON_PERMISSIONS.contains(action);

        if (!onGroup && !onPermission && !(arguments.length == 2 && action.equals("player"))) {
            return false;
        }

        String name = arguments[1];
        Optional<UUID> player = access.findByName(name);

        if (player.isEmpty()) {
            messages.send(sender, "unknown-player", Messages.value("player", name));
        } else if (onGroup) {
            changeGroup(sender, action, player.get(), name, arguments[2]);
        } else if (onPermission) {
            onPermission(sender, action, player.get(), name, arguments[2]);
        } else {
            show(sender, player.get(), name);
        }

        return true;
    }

    private void reload(CommandSender sender) {
        reload.get().ifPresentOrElse(
                problem -> messages.send(sender, "reload-failed", Messages.value("problem", problem)),
                () -> messages.send(sender, "reloaded"));
    }

    private void changeGroup(CommandSender sender, String action, UUID player, String name, String group) {
        boolean add = action.equals("add");
        Outcome outcome = add ? access.addGroup(player, group) : access.removeGroup(player, group);
        String message = switch (outcome) {
            case DONE -> add ? "group-added" : "group-removed";
            case UNCHANGED -> "unchanged";
            case UNKNOWN_GROUP -> "unknown-group";
            case EVERYONES_GROUP -> "everyones-group";
        };
        messages.send(sender, message, Messages.value("player", name),
                Messages.value("group", group.toLowerCase(Locale.ROOT)));
    }

    private void onPermission(CommandSender sender, String action, UUID player, String name, String text) {
        PermissionName permission;

        try {
            permission = new PermissionName(text);
        } catch (IllegalArgumentException exception) {
            messages.send(sender, "invalid-permission", Messages.value("input", text));
            return;
        }

        if (action.equals("check")) {
            check(sender, player, name, permission);
        } else {
            changePermission(sender, action, player, name, permission);
        }
    }

    private void changePermission(CommandSender sender, String action, UUID player, String name,
            PermissionName permission) {
        Outcome outcome = action.equals("unset")
                ? access.removePermission(player, permission)
                : access.setPermission(player, permission, action.equals("allow"));
        String done = switch (action) {
            case "allow" -> "permission-allowed";
            case "deny" -> "permission-denied";
            default -> "permission-unset";
        };
        messages.send(sender, outcome == Outcome.DONE ? done : "unchanged", Messages.value("player", name),
                Messages.value("permission", permission.text()));

        if (!action.equals("unset") && !permissions.declares(permission)) {
            messages.send(sender, "undeclared", Messages.value("permission", permission.text()));
        }
    }

    private void check(CommandSender sender, UUID player, String name, PermissionName permission) {
        boolean has = players.has(server.getOfflinePlayer(player), permission.text());
        messages.send(sender, has ? "check-allowed" : "check-denied", Messages.value("player", name),
                Messages.value("permission", permission.text()));

        // Another plugin may have the last word on a player who is online.
        Optional<Decision> decision = players.decision(player, permission.text())
                .filter(found -> found.allowed() == has);

        if (decision.isEmpty()) {
            messages.send(sender, "check-other");
        } else if (decision.get().group().isEmpty()) {
            messages.send(sender, "check-own");
        } else {
            messages.send(sender, "check-group", Messages.value("group", decision.get().group().get()));
        }
    }

    private void show(CommandSender sender, UUID player, String name) {
        Assignments assignments = access.assignments(player);
        List<String> groups = access.groupsOf(player).stream().map(Group::name).toList();
        List<String> missing = assignments.groups().stream().filter(group -> !groups.contains(group)).sorted().toList();

        messages.send(sender, "player-groups", Messages.value("player", name),
                Messages.value("groups", String.join(", ", groups)));

        if (!missing.isEmpty()) {
            messages.send(sender, "player-missing-groups", Messages.value("groups", String.join(", ", missing)));
        }

        assignments.permissions().entrySet().stream()
                .sorted(Map.Entry.comparingByKey(Comparator.comparing(PermissionName::text)))
                .forEach(entry -> messages.send(sender, entry.getValue() ? "player-allowed" : "player-denied",
                        Messages.value("permission", entry.getKey().text())));
    }

    /** Null, for the player's place, makes the server suggest the players online. */
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String label, String[] arguments) {
        return switch (arguments.length) {
            case 1 -> starting(Stream.of(List.of("player", "reload"), ON_GROUPS, ON_PERMISSIONS)
                    .flatMap(Collection::stream).toList(), arguments[0]);
            case 2 -> arguments[0].equals("reload") ? List.of() : null;
            case 3 -> starting(suggestions(arguments[0], arguments[1]), arguments[2]);
            default -> List.of();
        };
    }

    private Collection<String> suggestions(String action, String player) {
        Optional<Assignments> assignments = access.findByName(player).map(access::assignments);

        return switch (action) {
            case "add" -> access.groups().names();
            case "remove" -> assignments.map(Assignments::groups).orElse(Set.of());
            case "unset" -> assignments.map(Assignments::permissions).orElse(Map.of()).keySet().stream()
                    .map(PermissionName::text).toList();
            case "allow", "deny", "check" -> permissions.names();
            default -> List.of();
        };
    }

    private static List<String> starting(Collection<String> options, String text) {
        String start = text.toLowerCase(Locale.ROOT);

        return options.stream().filter(option -> option.startsWith(start)).sorted().toList();
    }
}
