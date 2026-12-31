package io.github.felipecoletti.fcpermissions.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** Who may do what. Safe for use by several threads. */
public final class Access {
    private final PlayerStore store;
    private final Catalog catalog;
    private final Consumer<UUID> changed;
    private Groups groups;

    /** {@code changed} is told of each player whose permissions changed, after the change was kept. */
    public Access(PlayerStore store, Groups groups, Catalog catalog, Consumer<UUID> changed) {
        this.store = store;
        this.groups = groups;
        this.catalog = catalog;
        this.changed = changed;
    }

    public synchronized void rename(UUID player, String name) {
        store.rename(player, name);
    }

    public synchronized Optional<UUID> findByName(String name) {
        return store.findByName(name);
    }

    public synchronized Groups groups() {
        return groups;
    }

    /** Changes the groups themselves. Who asks has to update the players online. */
    public synchronized void replaceGroups(Groups replacement) {
        groups = replacement;
    }

    /** The groups that players are in but no longer exist. They give nothing. */
    public synchronized List<String> missingGroups() {
        return store.groupsInUse().stream().filter(name -> groups.find(name).isEmpty()).sorted().toList();
    }

    public synchronized Assignments assignments(UUID player) {
        return store.load(player);
    }

    /** The groups the player is in, from the weakest to the strongest, without the ones these inherit. */
    public synchronized List<Group> groupsOf(UUID player) {
        Set<String> names = new HashSet<>(store.load(player).groups());
        names.add(groups.everyone().name());

        return groups.select(names);
    }

    public synchronized Outcome addGroup(UUID player, String name) {
        Optional<Group> group = groups.find(name);

        if (group.isEmpty()) {
            return Outcome.UNKNOWN_GROUP;
        }

        if (groupsOf(player).contains(group.get())) {
            return Outcome.UNCHANGED;
        }

        store.addGroup(player, group.get().name());
        changed.accept(player);

        return Outcome.DONE;
    }

    /** Also removes a group that no longer exists. */
    public synchronized Outcome removeGroup(UUID player, String name) {
        String group = name.toLowerCase(Locale.ROOT);

        if (group.equals(groups.everyone().name())) {
            return Outcome.EVERYONES_GROUP;
        }

        if (!store.load(player).groups().contains(group)) {
            return groups.find(group).isEmpty() ? Outcome.UNKNOWN_GROUP : Outcome.UNCHANGED;
        }

        store.removeGroup(player, group);
        changed.accept(player);

        return Outcome.DONE;
    }

    /** Allows or denies a permission to the player, whatever their groups say. */
    public synchronized Outcome setPermission(UUID player, PermissionName permission, boolean allowed) {
        if (Optional.of(allowed).equals(Optional.ofNullable(store.load(player).permissions().get(permission)))) {
            return Outcome.UNCHANGED;
        }

        store.setPermission(player, permission, allowed);
        changed.accept(player);

        return Outcome.DONE;
    }

    /** Leaves the permission to the player's groups again. */
    public synchronized Outcome removePermission(UUID player, PermissionName permission) {
        if (!store.load(player).permissions().containsKey(permission)) {
            return Outcome.UNCHANGED;
        }

        store.removePermission(player, permission);
        changed.accept(player);

        return Outcome.DONE;
    }

    /** The decision on each permission that something decides, in the order to give them to the server. */
    public synchronized Map<String, Decision> decisions(UUID player) {
        return Resolver.resolve(catalog, groups.withParents(groupsOf(player)), store.load(player).permissions());
    }

    /** The same as {@link #decisions(UUID)} for a player who is only in this group. */
    public synchronized Map<String, Decision> decisions(Group group) {
        List<Group> members = new ArrayList<>(List.of(groups.everyone(), group));

        return Resolver.resolve(catalog, groups.withParents(members), Map.of());
    }
}
