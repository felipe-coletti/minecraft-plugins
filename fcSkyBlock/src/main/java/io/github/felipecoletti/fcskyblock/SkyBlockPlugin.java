package io.github.felipecoletti.fcskyblock;

import io.github.felipecoletti.fcskyblock.domain.Expansions;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import io.github.felipecoletti.fcskyblock.integrations.IslandPlaceholders;
import io.github.felipecoletti.fcskyblock.storage.SqliteIslandStore;
import io.github.felipecoletti.fcskyblock.world.IslandBuilder;
import io.github.felipecoletti.fcskyblock.world.Outline;
import io.github.felipecoletti.fcskyblock.world.Protection;
import io.github.felipecoletti.fcskyblock.world.Travel;
import io.github.felipecoletti.fcskyblock.world.Visitors;
import io.github.felipecoletti.fcskyblock.world.VoidGenerator;
import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.money.Money;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Objects;

/** Puts the parts together. */
public class SkyBlockPlugin extends JavaPlugin {
    private static final String MAP = "island.nbt";

    private SqliteIslandStore store;
    private Creation creation;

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

        Path map = getDataFolder().toPath().resolve(MAP);

        if (Files.notExists(map)) {
            saveResource(MAP, false);
        }

        final IslandBuilder builder;

        try {
            builder = IslandBuilder.read(getServer().getStructureManager(), map, settings.chest());
        } catch (IllegalArgumentException exception) {
            disable(MAP + ": " + exception.getMessage());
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

        // Without Vault, its classes don't exist and nothing that uses them can be created.
        Money money = getServer().getPluginManager().isPluginEnabled("Vault")
                ? new Money(getServer().getServicesManager(), getLogger())
                : null;
        Purchase purchase = new Purchase(settings.world(), islands,
                new Expansions(islands, settings.rules().growth(), Clock.systemUTC()), money, new Outline(this),
                messages);

        Visitors visitors = new Visitors(world, islands);
        Travel travel = new Travel(world);
        Visits visits = new Visits(getServer(), getLogger(), islands, visitors, travel, messages);

        creation = new Creation(islands, cell -> builder.build(world, cell));

        getServer().getPluginManager().registerEvents(new Protection(settings.world(), islands, messages), this);
        getServer().getPluginManager().registerEvents(visitors, this);
        Objects.requireNonNull(getCommand("island")).setExecutor(new IslandCommand(getServer(), getLogger(), islands,
                creation, travel, messages, purchase, visits));

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new IslandPlaceholders(getServer(), islands, getPluginMeta().getVersion()).register();
        }
    }

    @Override
    public void onDisable() {
        if (creation != null) {
            creation.undoUnfinished();
        }

        if (store != null) {
            store.close();
        }
    }

    private void disable(String reason) {
        getLogger().severe(reason);
        getServer().getPluginManager().disablePlugin(this);
    }
}
