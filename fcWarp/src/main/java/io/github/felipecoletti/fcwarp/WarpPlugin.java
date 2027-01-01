package io.github.felipecoletti.fcwarp;

import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.util.Objects;

/** Puts the parts together. */
public class WarpPlugin extends JavaPlugin {
    private static final String WARPS = "warps.yml";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Warps warps;

        try {
            warps = new Warps(getDataFolder().toPath().resolve(WARPS));
        } catch (IOException | IllegalArgumentException exception) {
            getLogger().severe(WARPS + ": " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        ConfigurationSection texts = Objects.requireNonNull(getConfig().getConfigurationSection("messages"));
        Messages messages = new Messages(texts);
        Access access = new Access(getServer().getPluginManager());
        warps.names().forEach(access::declare);

        EditCommand edit = new EditCommand(warps, access, messages);
        Objects.requireNonNull(getCommand("warp")).setExecutor(new WarpCommand(warps, access, messages));
        Objects.requireNonNull(getCommand("setwarp")).setExecutor(edit);
        Objects.requireNonNull(getCommand("delwarp")).setExecutor(edit);
    }
}
