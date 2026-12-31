package io.github.felipecoletti.fcrankup.integrations;

import io.github.felipecoletti.fcrankup.domain.Groups;
import io.github.felipecoletti.fcrankup.domain.Ladder;
import io.github.felipecoletti.fcrankup.domain.Rank;
import io.github.felipecoletti.fcrankup.domain.Wallet;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.ServicesManager;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The economy and the permission plugin of the server, whichever they are.
 *
 * <p>They are looked up on each use, because they may start after this plugin or be replaced.
 */
public final class VaultServices {
    // Ranks hold in every world. Without a world, Vault would use the one the player is in.
    private static final String EVERY_WORLD = null;

    private final ServicesManager services;
    private final Logger logger;

    public VaultServices(ServicesManager services, Logger logger) {
        this.services = services;
        this.logger = logger;
    }

    /** What the server lacks for ranks to work at all, or empty. */
    public Optional<String> missing() {
        if (services.load(Economy.class) == null) {
            return Optional.of("no economy plugin is registered in Vault");
        }

        Permission permission = services.load(Permission.class);

        if (permission == null || !permission.hasGroupSupport()) {
            return Optional.of("no permission plugin with groups, such as LuckPerms, is registered in Vault");
        }

        return Optional.empty();
    }

    /** The groups of the ladder that the permission plugin doesn't have. */
    public List<String> unknownGroups(Ladder ladder) {
        String[] known = permission().getGroups();

        return ladder.ranks().stream()
                .map(Rank::group)
                .filter(group -> Arrays.stream(known).noneMatch(group::equalsIgnoreCase))
                .toList();
    }

    public String format(double amount) {
        return economy().format(amount);
    }

    public double balance(OfflinePlayer player) {
        return economy().getBalance(player);
    }

    public Wallet wallet(OfflinePlayer player) {
        return new Wallet() {
            @Override
            public boolean has(double amount) {
                return economy().has(player, amount);
            }

            @Override
            public boolean withdraw(double amount) {
                return confirmed("charge " + amount + " from", player,
                        () -> economy().withdrawPlayer(player, amount).transactionSuccess());
            }

            @Override
            public boolean deposit(double amount) {
                return confirmed("return " + amount + " to", player,
                        () -> economy().depositPlayer(player, amount).transactionSuccess());
            }
        };
    }

    public Groups groups(OfflinePlayer player) {
        return new Groups() {
            @Override
            public boolean contains(String group) {
                return permission().playerInGroup(EVERY_WORLD, player, group);
            }

            @Override
            public boolean add(String group) {
                return confirmed("add the group " + group + " to", player,
                        () -> permission().playerAddGroup(EVERY_WORLD, player, group));
            }

            @Override
            public boolean remove(String group) {
                return confirmed("remove the group " + group + " from", player,
                        () -> permission().playerRemoveGroup(EVERY_WORLD, player, group));
            }
        };
    }

    // An exception of the other plugin counts as a refusal, so a payment already made is still returned.
    private boolean confirmed(String action, OfflinePlayer player, Change change) {
        RuntimeException cause = null;

        try {
            if (change.run()) {
                return true;
            }
        } catch (RuntimeException exception) {
            cause = exception;
        }

        logger.log(Level.SEVERE, "Could not " + action + " " + player.getName(), cause);

        return false;
    }

    private Economy economy() {
        return required(Economy.class);
    }

    private Permission permission() {
        return required(Permission.class);
    }

    private <T> T required(Class<T> service) {
        T provider = services.load(service);

        if (provider == null) {
            throw new IllegalStateException("Vault lost its " + service.getSimpleName() + " provider");
        }

        return provider;
    }

    @FunctionalInterface
    private interface Change {
        boolean run();
    }
}
