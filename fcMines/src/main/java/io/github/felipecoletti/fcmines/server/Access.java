package io.github.felipecoletti.fcmines.server;

import io.github.felipecoletti.fcmines.domain.Mine;
import io.github.felipecoletti.fcmines.domain.Mines;
import org.bukkit.permissions.Permissible;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

/** Who enters each mine, by the permission {@code fcmines.mine.<name>}. */
public final class Access {
    private static final String PREFIX = "fcmines.mine.";

    private Access() {
    }

    /** Declares the permissions, for permission plugins to know them. */
    public static void declare(PluginManager plugins, Mines mines) {
        for (Mine mine : mines.all()) {
            if (plugins.getPermission(PREFIX + mine.name()) == null) {
                plugins.addPermission(new Permission(PREFIX + mine.name(),
                        "Allows to use the mine " + mine.name(), PermissionDefault.OP));
            }
        }
    }

    public static boolean has(Permissible player, Mine mine) {
        return player.hasPermission(PREFIX + mine.name());
    }
}
