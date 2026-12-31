package io.github.felipecoletti.fcshop.server;

import org.bukkit.entity.Player;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.PluginManager;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.Map;

/** Who sells for more, by the permission {@code fcshop.multiplier.<name>}. */
public final class Multipliers {
    private static final String PREFIX = "fcshop.multiplier.";

    private Multipliers() {
    }

    /** Declares the permissions. Without it, operators would have them all. */
    public static void declare(PluginManager plugins, Collection<String> names) {
        for (String name : names) {
            if (plugins.getPermission(PREFIX + name) == null) {
                plugins.addPermission(new Permission(PREFIX + name, "Allows to sell for more", PermissionDefault.FALSE));
            }
        }
    }

    /** The highest that the player has, or one. */
    public static BigDecimal of(Player player, Map<String, BigDecimal> multipliers) {
        return multipliers.entrySet().stream()
                .filter(entry -> player.hasPermission(PREFIX + entry.getKey()))
                .map(Map.Entry::getValue)
                .max(BigDecimal::compareTo)
                .orElse(BigDecimal.ONE);
    }
}
