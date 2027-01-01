package io.github.felipecoletti.fcchat;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.plugin.java.JavaPlugin;

/** Puts the parts together. */
public class ChatPlugin extends JavaPlugin {
    private static final String FORMAT = "format";

    @Override
    public void onEnable() {
        saveDefaultConfig();
        ChatFormat format;

        try {
            format = ChatFormat.parse(getConfig().getString(FORMAT, ""));
        } catch (IllegalArgumentException exception) {
            getLogger().severe("config.yml: " + FORMAT + " " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        getServer().getPluginManager().registerEvents(new ChatListener(format, PlaceholderAPI::setPlaceholders,
                getServer().getScheduler().getMainThreadExecutor(this)), this);
    }
}
