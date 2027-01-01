package io.github.felipecoletti.libraries.mines;

import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

/**
 * Who may do what in the mines of a plugin, by its permissions: {@code <plugin>.mine.<name>} to use a mine,
 * {@code <plugin>.build} to change what is in it and {@code <plugin>.admin} for the commands of the staff.
 */
public final class Access {
    private final String plugin;

    /** {@code plugin} is what the permissions start with. */
    public Access(String plugin) {
        this.plugin = plugin;
    }

    /** Declares the permissions of the mines, for permission plugins to know them. */
    public void declare(PluginManager plugins, Mines<?> mines) {
        for (Mine mine : mines.all()) {
            if (plugins.getPermission(permission(mine)) == null) {
                plugins.addPermission(new Permission(permission(mine), "Allows to use the mine " + mine.name(),
                        PermissionDefault.OP));
            }
        }
    }

    public boolean mayUse(Permissible player, Mine mine) {
        return player.hasPermission(permission(mine));
    }

    public boolean mayBuild(Permissible player) {
        return player.hasPermission(plugin + ".build");
    }

    boolean isStaff(Permissible sender) {
        return sender.hasPermission(plugin + ".admin");
    }

    private String permission(Mine mine) {
        return plugin + ".mine." + mine.name();
    }
}
