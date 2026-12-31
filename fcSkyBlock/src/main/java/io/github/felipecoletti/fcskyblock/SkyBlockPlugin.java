package io.github.felipecoletti.fcskyblock;

import io.github.felipecoletti.fcskyblock.domain.Islands;
import io.github.felipecoletti.fcskyblock.integrations.IslandPlaceholders;
import io.github.felipecoletti.fcskyblock.storage.SqliteIslandStore;
import io.github.felipecoletti.fcskyblock.world.IslandBuilder;
import io.github.felipecoletti.fcskyblock.world.Protection;
import io.github.felipecoletti.fcskyblock.world.Travel;
import io.github.felipecoletti.fcskyblock.world.VoidGenerator;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.time.Clock;
import java.util.Objects;

/** Puts the parts together. */
public class SkyBlockPlugin extends JavaPlugin {
    private SqliteIslandStore store;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Settings settings;

        try {
            settings = Settings.read(getConfig());
        } catch (IllegalArgumentException exception) {
            disable("config.yml: " + exception.getMessage());
            return;
        }

        // Someone else's world: building islands in it would destroy what it has.
        if (getServer().getWorld(settings.world()) != null) {
            disable("The world " + settings.world() + " is already loaded. Choose another name in config.yml or, "
                    + "after a /reload, restart the server.");
            return;
        }

        World world = Objects.requireNonNull(new WorldCreator(settings.world())
                .generator(new VoidGenerator())
                .generateStructures(false)
                .createWorld());
        store = new SqliteIslandStore(getDataFolder().toPath().resolve("islands.db"));
        Islands islands = new Islands(store, settings.rules(), Clock.systemUTC());
        ConfigurationSection texts = Objects.requireNonNull(getConfig().getConfigurationSection("messages"));
        Messages messages = new Messages(texts);

        getServer().getPluginManager().registerEvents(new Protection(settings.world(), islands, messages), this);
        Objects.requireNonNull(getCommand("island")).setExecutor(new IslandCommand(getServer(), getLogger(), islands,
                new IslandBuilder(world, settings.chest()), new Travel(world), messages));

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new IslandPlaceholders(getServer(), islands, getPluginMeta().getVersion()).register();
        }
    }

    @Override
    public void onDisable() {
        if (store != null) {
            store.close();
        }
    }

    private void disable(String reason) {
        getLogger().severe(reason);
        getServer().getPluginManager().disablePlugin(this);
    }
}
