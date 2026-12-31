package io.github.felipecoletti.fcpermissions.server;

import io.github.felipecoletti.fcpermissions.domain.Catalog;
import io.github.felipecoletti.fcpermissions.domain.PermissionName;
import org.bukkit.permissions.Permission;
import org.bukkit.plugin.PluginManager;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** The permissions that the plugins of the server declare. */
public final class ServerPermissions implements Catalog {
    // Two dots, which no plugin would write: whoever has this permission has all that its player has.
    private static final String OF_PLAYER = "fcpermissions..player.";

    private final PluginManager plugins;

    public ServerPermissions(PluginManager plugins) {
        this.plugins = plugins;
    }

    /** The permission that holds all that this plugin gives to a player. Never listed among the declared ones. */
    static String ofPlayer(UUID player) {
        return OF_PLAYER + player;
    }

    @Override
    public Set<String> names() {
        return plugins.getPermissions().stream()
                .map(permission -> permission.getName().toLowerCase(Locale.ROOT))
                .filter(name -> !name.startsWith(OF_PLAYER))
                .collect(Collectors.toSet());
    }

    @Override
    public Map<String, Boolean> children(String name) {
        Permission permission = plugins.getPermission(name);

        if (permission == null) {
            return Map.of();
        }

        Map<String, Boolean> children = new HashMap<>();
        permission.getChildren().forEach((child, value) -> children.put(child.toLowerCase(Locale.ROOT), value));

        return children;
    }

    /** What the server answers for a permission that nothing decides. */
    boolean byDefault(String name, boolean operator) {
        Permission permission = plugins.getPermission(name);

        return (permission == null ? Permission.DEFAULT_PERMISSION : permission.getDefault()).getValue(operator);
    }

    /** Whether some plugin declares one of these permissions. */
    public boolean declares(PermissionName permission) {
        return names().stream().anyMatch(permission::covers);
    }
}
