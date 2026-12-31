package io.github.felipecoletti.fcrankup;

import io.github.felipecoletti.fcrankup.commands.RanksCommand;
import io.github.felipecoletti.fcrankup.commands.RankUpCommand;
import io.github.felipecoletti.fcrankup.domain.Ladder;
import io.github.felipecoletti.fcrankup.integrations.RankPlaceholders;
import io.github.felipecoletti.fcrankup.integrations.VaultServices;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.command.CommandExecutor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Objects;

/** Puts the parts together. */
public class RankUpPlugin extends JavaPlugin implements Listener {
    private Ladder ladder;
    private VaultServices vault;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        try {
            ladder = Settings.ladder(getConfig());
        } catch (IllegalArgumentException exception) {
            disable("config.yml: " + exception.getMessage());
            return;
        }

        vault = new VaultServices(getServer().getServicesManager(), getLogger());
        ConfigurationSection texts = Objects.requireNonNull(getConfig().getConfigurationSection("messages"));
        Messages messages = new Messages(texts);

        register("rankup", new RankUpCommand(ladder, vault, messages));
        register("ranks", new RanksCommand(ladder, vault, messages));
        getServer().getPluginManager().registerEvents(this, this);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new RankPlaceholders(ladder, vault, getPluginMeta().getVersion()).register();
        }
    }

    /** Checks the other plugins only now, because an economy may start after this plugin. */
    @EventHandler
    public void onServerLoad(ServerLoadEvent event) {
        vault.missing().ifPresentOrElse(this::disable, this::warnOfUnknownGroups);
    }

    private void warnOfUnknownGroups() {
        List<String> unknown = vault.unknownGroups(ladder);

        if (!unknown.isEmpty()) {
            getLogger().warning("Nobody can buy these ranks until their groups are created in the permission plugin: "
                    + String.join(", ", unknown));
        }
    }

    private void disable(String reason) {
        getLogger().severe(reason);
        getServer().getPluginManager().disablePlugin(this);
    }

    private void register(String command, CommandExecutor executor) {
        Objects.requireNonNull(getCommand(command)).setExecutor(executor);
    }
}
