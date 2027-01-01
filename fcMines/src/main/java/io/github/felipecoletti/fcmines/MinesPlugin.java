package io.github.felipecoletti.fcmines;

import io.github.felipecoletti.fcmines.domain.NaturalMine;
import io.github.felipecoletti.fcmines.domain.RestingOres;
import io.github.felipecoletti.fcmines.server.Restorer;
import io.github.felipecoletti.fcmines.storage.SqliteRestStore;
import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.mines.Access;
import io.github.felipecoletti.libraries.mines.MineCommand;
import io.github.felipecoletti.libraries.mines.MineGuard;
import io.github.felipecoletti.libraries.mines.Mines;
import io.github.felipecoletti.libraries.mines.MonsterSpawner;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;

/** Puts the parts together. */
public class MinesPlugin extends JavaPlugin {
    private static final String MINES = "mines.yml";
    private static final int TICKS_PER_SECOND = 20;
    private static final int TICKS_BETWEEN_MONSTERS = 40;

    private final Access access = new Access("fcmines");

    private SqliteRestStore rests;
    private Mines<NaturalMine> mines;
    private MonsterSpawner<NaturalMine> spawner;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!Files.exists(minesFile())) {
            saveResource(MINES, false);
        }

        try {
            mines = readMines();
        } catch (IOException | IllegalArgumentException exception) {
            getLogger().severe(MINES + ": " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        ConfigurationSection texts = Objects.requireNonNull(getConfig().getConfigurationSection("messages"));
        Messages messages = new Messages(texts);
        rests = new SqliteRestStore(getDataFolder().toPath().resolve("ores.db"));
        RestingOres resting = new RestingOres(rests, Clock.systemUTC());
        Restorer restorer = new Restorer(this, resting);
        NaturalKind kind = new NaturalKind(resting, restorer, access, messages);

        Objects.requireNonNull(getCommand("mine")).setExecutor(
                new MineCommand<>(getServer(), () -> mines, access, kind, this::reloadMines, messages));
        getServer().getPluginManager().registerEvents(new MineGuard<>(() -> mines, access, kind, messages), this);
        spawner = new MonsterSpawner<>(getServer(), () -> mines, new SplittableRandom());
        getServer().getPluginManager().registerEvents(spawner, this);
        getServer().getScheduler().runTaskTimer(this, spawner, TICKS_BETWEEN_MONSTERS, TICKS_BETWEEN_MONSTERS);
        // The first time only after every plugin has started: some of them load worlds.
        getServer().getScheduler().runTaskTimer(this, restorer::restoreDue, 1, TICKS_PER_SECOND);
    }

    @Override
    public void onDisable() {
        if (spawner != null) {
            spawner.clear();
        }

        if (rests != null) {
            rests.close();
        }
    }

    private Path minesFile() {
        return getDataFolder().toPath().resolve(MINES);
    }

    private Mines<NaturalMine> readMines() throws IOException {
        Mines<NaturalMine> read = MinesFile.parse(Files.readString(minesFile()));
        access.declare(getServer().getPluginManager(), read);

        return read;
    }

    /** Keeps the mines as they were when something is wrong with the file, and says what. */
    private Optional<String> reloadMines() {
        try {
            mines = readMines();
        } catch (IOException | IllegalArgumentException exception) {
            return Optional.of(String.valueOf(exception.getMessage()));
        }

        return Optional.empty();
    }
}
