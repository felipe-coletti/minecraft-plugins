package io.github.felipecoletti.fcpermissions.integrations;

import io.github.felipecoletti.fcpermissions.domain.Access;
import io.github.felipecoletti.fcpermissions.domain.Decision;
import io.github.felipecoletti.fcpermissions.domain.Group;
import io.github.felipecoletti.fcpermissions.domain.Outcome;
import io.github.felipecoletti.fcpermissions.domain.PermissionName;
import io.github.felipecoletti.fcpermissions.server.OnlinePlayers;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * The permissions, for the plugins that reach them through Vault.
 *
 * <p>The world that Vault asks about is ignored: permissions hold in every one. A change answers whether the player
 * is now as asked. The groups themselves can't be changed: they belong to {@code groups.yml}.
 */
public final class VaultPermission extends Permission {
    private final Server server;
    private final Access access;
    private final OnlinePlayers players;

    public VaultPermission(Plugin owner, Access access, OnlinePlayers players) {
        this.plugin = owner;
        this.server = owner.getServer();
        this.access = access;
        this.players = players;
    }

    @Override
    public String getName() {
        return plugin.getName();
    }

    @Override
    public boolean isEnabled() {
        return plugin.isEnabled();
    }

    @Override
    public boolean hasSuperPermsCompat() {
        return true;
    }

    @Override
    public boolean hasGroupSupport() {
        return true;
    }

    @Override
    public String[] getGroups() {
        return access.groups().names().toArray(String[]::new);
    }

    @Override
    public boolean groupHas(String world, String group, String permission) {
        return access.groups().find(group)
                .map(found -> access.decisions(found).get(permission.toLowerCase(Locale.ROOT)))
                .map(Decision::allowed)
                .orElse(false);
    }

    @Override
    public boolean groupAdd(String world, String group, String permission) {
        return false;
    }

    @Override
    public boolean groupRemove(String world, String group, String permission) {
        return false;
    }

    // Vault turns a player into their name, which may since belong to someone else. Not here.

    @Override
    public boolean playerHas(String world, OfflinePlayer player, String permission) {
        return players.has(player, permission);
    }

    @Override
    public boolean playerAdd(String world, OfflinePlayer player, String permission) {
        return add(player.getUniqueId(), permission);
    }

    @Override
    public boolean playerRemove(String world, OfflinePlayer player, String permission) {
        return remove(player.getUniqueId(), permission);
    }

    @Override
    public boolean playerInGroup(String world, OfflinePlayer player, String group) {
        return inGroup(player.getUniqueId(), group);
    }

    @Override
    public boolean playerAddGroup(String world, OfflinePlayer player, String group) {
        return isAsAsked(access.addGroup(player.getUniqueId(), group));
    }

    @Override
    public boolean playerRemoveGroup(String world, OfflinePlayer player, String group) {
        return isAsAsked(access.removeGroup(player.getUniqueId(), group));
    }

    @Override
    public String[] getPlayerGroups(String world, OfflinePlayer player) {
        return groups(player.getUniqueId());
    }

    @Override
    public String getPrimaryGroup(String world, OfflinePlayer player) {
        return groups(player.getUniqueId())[0];
    }

    @Override
    @Deprecated
    public boolean playerHas(String world, String player, String permission) {
        return check(player, id -> players.has(server.getOfflinePlayer(id), permission));
    }

    @Override
    @Deprecated
    public boolean playerAdd(String world, String player, String permission) {
        return check(player, id -> add(id, permission));
    }

    @Override
    @Deprecated
    public boolean playerRemove(String world, String player, String permission) {
        return check(player, id -> remove(id, permission));
    }

    @Override
    @Deprecated
    public boolean playerInGroup(String world, String player, String group) {
        return check(player, id -> inGroup(id, group));
    }

    @Override
    @Deprecated
    public boolean playerAddGroup(String world, String player, String group) {
        return check(player, id -> isAsAsked(access.addGroup(id, group)));
    }

    @Override
    @Deprecated
    public boolean playerRemoveGroup(String world, String player, String group) {
        return check(player, id -> isAsAsked(access.removeGroup(id, group)));
    }

    @Override
    @Deprecated
    public String[] getPlayerGroups(String world, String player) {
        return access.findByName(player).map(this::groups).orElseGet(() -> new String[0]);
    }

    @Override
    @Deprecated
    public String getPrimaryGroup(String world, String player) {
        return access.findByName(player).map(id -> groups(id)[0]).orElse(null);
    }

    private boolean check(String player, Function<UUID, Boolean> question) {
        return access.findByName(player).map(question).orElse(false);
    }

    private boolean add(UUID player, String permission) {
        return parse(permission).map(name -> isAsAsked(access.setPermission(player, name, true))).orElse(false);
    }

    private boolean remove(UUID player, String permission) {
        return parse(permission).map(name -> isAsAsked(access.removePermission(player, name))).orElse(false);
    }

    private static Optional<PermissionName> parse(String permission) {
        try {
            return Optional.of(new PermissionName(permission));
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private boolean inGroup(UUID player, String group) {
        return access.groupsOf(player).stream().map(Group::name).anyMatch(group::equalsIgnoreCase);
    }

    /** The strongest first. */
    private String[] groups(UUID player) {
        List<Group> groups = access.groupsOf(player);

        return groups.reversed().stream().map(Group::name).toArray(String[]::new);
    }

    private static boolean isAsAsked(Outcome outcome) {
        return outcome == Outcome.DONE || outcome == Outcome.UNCHANGED;
    }
}
