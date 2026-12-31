package io.github.felipecoletti.fcpermissions;

import io.github.felipecoletti.fcpermissions.domain.Access;
import io.github.felipecoletti.fcpermissions.domain.Groups;
import io.github.felipecoletti.fcpermissions.integrations.GroupPlaceholder;
import io.github.felipecoletti.fcpermissions.integrations.VaultPermission;
import io.github.felipecoletti.fcpermissions.server.OnlinePlayers;
import io.github.felipecoletti.fcpermissions.server.ServerPermissions;
import io.github.felipecoletti.fcpermissions.storage.GroupsFile;
import io.github.felipecoletti.fcpermissions.storage.SqlitePlayerStore;
import io.github.felipecoletti.libraries.messages.Messages;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Puts the parts together. */
public class PermissionsPlugin extends JavaPlugin {
    private static final String GROUPS = "groups.yml";

    private SqlitePlayerStore store;
    private Access access;
    private OnlinePlayers players;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Path file = getDataFolder().toPath().resolve(GROUPS);

        if (!Files.exists(file)) {
            saveResource(GROUPS, false);
        }

        Groups groups;

        try {
            groups = readGroups();
        } catch (IOException | IllegalArgumentException exception) {
            getLogger().severe(GROUPS + ": " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        store = new SqlitePlayerStore(getDataFolder().toPath().resolve("players.db"));
        ServerPermissions permissions = new ServerPermissions(getServer().getPluginManager());
        access = new Access(store, groups, permissions, player -> players.refresh(player));
        players = new OnlinePlayers(this, access, permissions);
        warnOfMissingGroups();

        getServer().getPluginManager().registerEvents(players, this);
        getServer().getOnlinePlayers().forEach(players::add);

        ConfigurationSection texts = Objects.requireNonNull(getConfig().getConfigurationSection("messages"));
        Objects.requireNonNull(getCommand("permissions")).setExecutor(new PermissionsCommand(getServer(), access,
                players, permissions, this::reloadGroups, new Messages(texts)));

        if (getServer().getPluginManager().isPluginEnabled("Vault")) {
            getServer().getServicesManager().register(
                    Permission.class, new VaultPermission(this, access, players), this, ServicePriority.Normal);
        }

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new GroupPlaceholder(access, getPluginMeta().getVersion()).register();
        }
    }

    @Override
    public void onDisable() {
        if (players != null) {
            players.removeAll();
        }

        if (store != null) {
            store.close();
        }
    }

    private Groups readGroups() throws IOException {
        return GroupsFile.parse(Files.readString(getDataFolder().toPath().resolve(GROUPS)));
    }

    /** Keeps the groups as they were when something is wrong with the file, and says what. */
    private Optional<String> reloadGroups() {
        try {
            access.replaceGroups(readGroups());
        } catch (IOException | IllegalArgumentException exception) {
            return Optional.of(String.valueOf(exception.getMessage()));
        }

        players.refreshAll();
        warnOfMissingGroups();

        return Optional.empty();
    }

    private void warnOfMissingGroups() {
        List<String> missing = access.missingGroups();

        if (!missing.isEmpty()) {
            getLogger().warning("Some players are in groups that " + GROUPS + " doesn't have. They give nothing, but "
                    + "a new group with the same name would have these players: " + String.join(", ", missing));
        }
    }
}
