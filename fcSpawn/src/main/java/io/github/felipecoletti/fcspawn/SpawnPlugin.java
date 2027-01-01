package io.github.felipecoletti.fcspawn;

import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.Objects;

/** Puts the parts together. */
public class SpawnPlugin extends JavaPlugin {
    private static final String SPAWN = "spawn.yml";
    private static final String EVERY_JOIN = "every-join";

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!getConfig().isBoolean(EVERY_JOIN)) {
            disable("config.yml: " + EVERY_JOIN + " must be true or false");
            return;
        }

        SpawnFile file;

        try {
            file = new SpawnFile(getDataFolder().toPath().resolve(SPAWN));
        } catch (IOException | IllegalArgumentException exception) {
            disable(SPAWN + ": " + exception.getMessage());
            return;
        }

        ConfigurationSection texts = Objects.requireNonNull(getConfig().getConfigurationSection("messages"));
        Messages messages = new Messages(texts);
        Objects.requireNonNull(getCommand("spawn")).setExecutor(new SpawnCommand(file, messages));
        Objects.requireNonNull(getCommand("setspawn")).setExecutor(new SetSpawnCommand(file, messages));
        getServer().getPluginManager().registerEvents(
                new Entrance(getServer(), file, getConfig().getBoolean(EVERY_JOIN)), this);
    }

    private void disable(String reason) {
        getLogger().severe(reason);
        getServer().getPluginManager().disablePlugin(this);
    }
}
