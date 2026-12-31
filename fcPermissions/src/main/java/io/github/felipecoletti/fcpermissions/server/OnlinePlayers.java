package io.github.felipecoletti.fcpermissions.server;

import io.github.felipecoletti.fcpermissions.domain.Access;
import io.github.felipecoletti.fcpermissions.domain.Decision;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Gives the players online the permissions that {@link Access} decides, so any plugin sees them. */
public final class OnlinePlayers implements Listener {
    private final Plugin plugin;
    private final Access access;
    private final ServerPermissions permissions;
    private final Map<UUID, PermissionAttachment> attachments = new HashMap<>();

    public OnlinePlayers(Plugin plugin, Access access, ServerPermissions permissions) {
        this.plugin = plugin;
        this.access = access;
        this.permissions = permissions;
    }

    // First of all, so the permissions are there when other plugins react to the same event.
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent event) {
        add(event.getPlayer());
    }

    // Last of all, for the same reason.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        remove(event.getPlayer());
    }

    // A plugin that starts later may declare permissions that a wildcard covers.
    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        refreshAll();
    }

    public void add(Player player) {
        access.rename(player.getUniqueId(), player.getName());
        refresh(player);
    }

    public void refreshAll() {
        List.copyOf(plugin.getServer().getOnlinePlayers()).forEach(this::refresh);
    }

    public void removeAll() {
        List.copyOf(plugin.getServer().getOnlinePlayers()).forEach(this::remove);
    }

    /** Whether the player has the permission, online or not. */
    public boolean has(OfflinePlayer player, String permission) {
        Player online = player.getPlayer();

        if (online != null) {
            return online.hasPermission(permission);
        }

        return decision(player.getUniqueId(), permission).map(Decision::allowed)
                .orElseGet(() -> permissions.byDefault(permission, player.isOp()));
    }

    /** What was decided here about a permission. Empty when it is left to the server. */
    public Optional<Decision> decision(UUID player, String permission) {
        return Optional.ofNullable(access.decisions(player).get(permission.toLowerCase(Locale.ROOT)));
    }

    /** Applies again what a player has. Any thread may ask for it. */
    public void refresh(UUID player) {
        if (!plugin.getServer().isPrimaryThread()) {
            plugin.getServer().getScheduler().runTask(plugin, () -> refresh(player));
            return;
        }

        Player online = plugin.getServer().getPlayer(player);

        if (online != null) {
            refresh(online);
        }
    }

    // All goes into one permission, as what it brings along: the server recalculates everything a player has each time
    // something is added to them, which would be once for each permission.
    private void refresh(Player player) {
        String name = ServerPermissions.ofPlayer(player.getUniqueId());
        Permission permission = plugin.getServer().getPluginManager().getPermission(name);

        if (permission == null) {
            permission = new Permission(name, PermissionDefault.FALSE);
            plugin.getServer().getPluginManager().addPermission(permission);
        }

        Map<String, Boolean> children = permission.getChildren();
        children.clear();
        access.decisions(player.getUniqueId()).forEach((child, decision) -> children.put(child, decision.allowed()));

        if (attachments.containsKey(player.getUniqueId())) {
            player.recalculatePermissions();
        } else {
            attachments.put(player.getUniqueId(), player.addAttachment(plugin, name, true));
        }

        // The game only suggests the commands it was told that the player may use.
        player.updateCommands();
    }

    private void remove(Player player) {
        PermissionAttachment attachment = attachments.remove(player.getUniqueId());

        if (attachment != null) {
            attachment.remove();
        }

        plugin.getServer().getPluginManager().removePermission(ServerPermissions.ofPlayer(player.getUniqueId()));
    }
}
