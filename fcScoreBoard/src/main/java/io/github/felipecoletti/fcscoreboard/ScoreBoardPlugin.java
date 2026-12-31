package io.github.felipecoletti.fcscoreboard;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the parts together. */
public class ScoreBoardPlugin extends JavaPlugin {
    @Override
    public void onEnable() {
        saveDefaultConfig();
        Settings settings;

        try {
            settings = Settings.read(getConfig());
        } catch (IllegalArgumentException exception) {
            getLogger().severe("config.yml: " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        Sidebars sidebars = new Sidebars(
                getServer(), settings, PaperPanel::new, PlaceholderAPI::setPlaceholders);
        getServer().getPluginManager().registerEvents(sidebars, this);
        // On the main thread, because placeholders of other plugins may read the world.
        getServer().getScheduler().runTaskTimer(this, sidebars, 1, settings.updateInterval());
    }
}
