package io.github.felipecoletti.fcminesclassic;

import io.github.felipecoletti.fcminesclassic.domain.ClassicMine;
import io.github.felipecoletti.fcminesclassic.domain.Refills;
import io.github.felipecoletti.fcminesclassic.integrations.MinePlaceholders;
import io.github.felipecoletti.fcminesclassic.server.Filler;
import io.github.felipecoletti.fcminesclassic.storage.SqliteApprovals;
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
public class ClassicMinesPlugin extends JavaPlugin {
    private static final String MINES = "mines.yml";
    private static final int TICKS_PER_SECOND = 20;
    private static final int TICKS_BETWEEN_MONSTERS = 40;

    private final Access access = new Access("fcminesclassic");

    private SqliteApprovals approvals;
    private Refills refills;
    private Filler filler;
    private MonsterSpawner<ClassicMine> spawner;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!Files.exists(minesFile())) {
            saveResource(MINES, false);
        }

        Mines<ClassicMine> mines;

        try {
            mines = readMines();
        } catch (IOException | IllegalArgumentException exception) {
            getLogger().severe(MINES + ": " + exception.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        ConfigurationSection texts = Objects.requireNonNull(getConfig().getConfigurationSection("messages"));
        Messages messages = new Messages(texts);
        approvals = new SqliteApprovals(getDataFolder().toPath().resolve("approvals.db"));
        refills = new Refills(mines, approvals, Clock.systemUTC());
        filler = new Filler(this, refills, new SplittableRandom(), player -> messages.send(player, "taken-out"));
        ClassicKind kind = new ClassicKind(refills, filler, messages);
        warnOfWaiting();

        Objects.requireNonNull(getCommand("classicmine")).setExecutor(
                new MineCommand<>(getServer(), refills::mines, access, kind, this::reloadMines, messages));
        getServer().getPluginManager().registerEvents(new MineGuard<>(refills::mines, access, kind, messages), this);
        spawner = new MonsterSpawner<>(getServer(), refills::mines, new SplittableRandom());
        getServer().getPluginManager().registerEvents(spawner, this);
        getServer().getScheduler().runTaskTimer(this, spawner, TICKS_BETWEEN_MONSTERS, TICKS_BETWEEN_MONSTERS);
        // The first time only after every plugin has started: some of them load worlds.
        getServer().getScheduler().runTaskTimer(this, filler::fillDue, 1, TICKS_PER_SECOND);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new MinePlaceholders(refills, getPluginMeta().getVersion()).register();
        }
    }

    @Override
    public void onDisable() {
        if (spawner != null) {
            spawner.clear();
        }

        if (filler != null) {
            filler.cancelAll();
        }

        if (approvals != null) {
            approvals.close();
        }
    }

    private Path minesFile() {
        return getDataFolder().toPath().resolve(MINES);
    }

    private Mines<ClassicMine> readMines() throws IOException {
        Mines<ClassicMine> read = MinesFile.parse(Files.readString(minesFile()));
        access.declare(getServer().getPluginManager(), read);

        return read;
    }

    /** Keeps the mines as they were when something is wrong with the file, and says what. */
    private Optional<String> reloadMines() {
        Mines<ClassicMine> mines;

        try {
            mines = readMines();
        } catch (IOException | IllegalArgumentException exception) {
            return Optional.of(String.valueOf(exception.getMessage()));
        }

        filler.cancelAll();
        refills.replace(mines);
        warnOfWaiting();

        return Optional.empty();
    }

    private void warnOfWaiting() {
        for (ClassicMine mine : refills.waiting()) {
            getLogger().warning("The mine " + mine.name() + " is new or was moved. It is only filled after "
                    + "/classicmine refill " + mine.name() + ", because that erases whatever is in its area.");
        }
    }
}
