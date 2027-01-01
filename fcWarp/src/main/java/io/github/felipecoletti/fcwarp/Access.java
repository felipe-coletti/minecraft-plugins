package io.github.felipecoletti.fcwarp;

import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

/** Who may go to each warp: everyone, until a permission plugin denies {@code fcwarp.warp.<name>}. */
final class Access {
    private final PluginManager plugins;

    Access(PluginManager plugins) {
        this.plugins = plugins;
    }

    /** Declares the permission of a warp. Without it, the server would only let operators in. */
    void declare(String warp) {
        if (plugins.getPermission(permission(warp)) == null) {
            plugins.addPermission(new Permission(permission(warp), "Allows to go to the warp " + warp,
                    PermissionDefault.TRUE));
        }
    }

    void forget(String warp) {
        plugins.removePermission(permission(warp));
    }

    boolean mayUse(Permissible player, String warp) {
        return player.hasPermission(permission(warp));
    }

    private static String permission(String warp) {
        return "fcwarp.warp." + warp;
    }
}
