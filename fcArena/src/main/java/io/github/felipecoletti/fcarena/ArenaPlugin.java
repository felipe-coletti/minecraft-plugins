package io.github.felipecoletti.fcarena;

import io.github.felipecoletti.fcarena.domain.Arenas;
import io.github.felipecoletti.fcarena.domain.Combat;
import io.github.felipecoletti.fcarena.domain.Matches;
import io.github.felipecoletti.libraries.messages.Messages;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/** Puts the parts together. */
public class ArenaPlugin extends JavaPlugin {
    private static final String ARENAS = "arenas.yml";
    private static final String COMBAT = "combat-seconds";
    private static final String KEEP = "keep-items";
    private static final int TICKS_BETWEEN_CHECKS = 10;

    private Arenas arenas = new Arenas(List.of());
    private Messages messages;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (Files.notExists(file())) {
            saveResource(ARENAS, false);
        }

        if (!getConfig().isInt(COMBAT) || getConfig().getInt(COMBAT) < 0) {
            disable("config.yml: " + COMBAT + " must be a whole number, zero or more");
            return;
        }

        if (!getConfig().isBoolean(KEEP)) {
            disable("config.yml: " + KEEP + " must be true or false");
            return;
        }

        try {
            arenas = read();
        } catch (IOException | IllegalArgumentException exception) {
            disable(ARENAS + ": " + exception.getMessage());
            return;
        }

        ConfigurationSection texts = Objects.requireNonNull(getConfig().getConfigurationSection("messages"));
        messages = new Messages(texts);
        Clock clock = Clock.systemUTC();
        Combat combat = new Combat(Duration.ofSeconds(getConfig().getInt(COMBAT)), clock);
        Matches matches = new Matches(clock);
        Rules rules = new Rules(() -> arenas, matches, combat);
        Duels duels = new Duels(this, matches, combat, messages);

        getServer().getPluginManager().registerEvents(new PvpListener(rules, combat, messages), this);
        getServer().getPluginManager().registerEvents(
                new FightListener(rules, combat, duels, messages, getConfig().getBoolean(KEEP)), this);
        getServer().getScheduler().runTaskTimer(this, duels, TICKS_BETWEEN_CHECKS, TICKS_BETWEEN_CHECKS);
        Objects.requireNonNull(getCommand("arena")).setExecutor(
                new ArenaCommand(getServer(), () -> arenas, rules, matches, duels, messages, this::reload));
    }

    /** A file with a mistake changes nothing. */
    private void reload(CommandSender sender) {
        try {
            arenas = read();
            messages.send(sender, "reloaded");
        } catch (IOException | IllegalArgumentException exception) {
            messages.send(sender, "reload-failed", Messages.value("problem", exception.getMessage()));
        }
    }

    private Arenas read() throws IOException {
        return ArenaFile.parse(Files.readString(file()));
    }

    private Path file() {
        return getDataFolder().toPath().resolve(ARENAS);
    }

    private void disable(String reason) {
        getLogger().severe(reason);
        getServer().getPluginManager().disablePlugin(this);
    }
}
