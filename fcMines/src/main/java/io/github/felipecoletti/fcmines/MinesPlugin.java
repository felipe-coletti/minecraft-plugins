package io.github.felipecoletti.fcmines;

import io.github.felipecoletti.fcmines.domain.ClassicMine;
import io.github.felipecoletti.fcmines.domain.Mines;
import io.github.felipecoletti.fcmines.domain.Refills;
import io.github.felipecoletti.fcmines.domain.RestingOres;
import io.github.felipecoletti.fcmines.integrations.MinePlaceholders;
import io.github.felipecoletti.fcmines.server.Access;
import io.github.felipecoletti.fcmines.server.Filler;
import io.github.felipecoletti.fcmines.server.Guard;
import io.github.felipecoletti.fcmines.server.Restorer;
import io.github.felipecoletti.fcmines.storage.SqliteApprovals;
import io.github.felipecoletti.fcmines.storage.SqliteRestStore;
import io.github.felipecoletti.libraries.messages.Messages;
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

    private SqliteApprovals approvals;
    private SqliteRestStore rests;
    private Refills refills;
    private Filler filler;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        if (!Files.exists(minesFile())) {
            saveResource(MINES, false);
        }

        Mines mines;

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
        rests = new SqliteRestStore(getDataFolder().toPath().resolve("ores.db"));
        RestingOres resting = new RestingOres(rests, Clock.systemUTC());
        Restorer restorer = new Restorer(this, resting);
        warnOfWaiting();

        Objects.requireNonNull(getCommand("mine")).setExecutor(
                new MineCommand(getServer(), refills, resting, filler, this::reloadMines, messages));
        getServer().getPluginManager().registerEvents(
                new Guard(refills, restorer, (player, message) -> messages.send(player, message)), this);
        // The first time only after every plugin has started: some of them load worlds.
        getServer().getScheduler().runTaskTimer(this, () -> {
            filler.fillDue();
            restorer.restoreDue();
        }, 1, TICKS_PER_SECOND);

        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            new MinePlaceholders(refills, getPluginMeta().getVersion()).register();
        }
    }

    @Override
    public void onDisable() {
        if (filler != null) {
            filler.cancelAll();
        }

        if (approvals != null) {
            approvals.close();
        }

        if (rests != null) {
            rests.close();
        }
    }

    private Path minesFile() {
        return getDataFolder().toPath().resolve(MINES);
    }

    private Mines readMines() throws IOException {
        Mines mines = MinesFile.parse(Files.readString(minesFile()));
        Access.declare(getServer().getPluginManager(), mines);

        return mines;
    }

    /** Keeps the mines as they were when something is wrong with the file, and says what. */
    private Optional<String> reloadMines() {
        Mines mines;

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
                    + "/mine refill " + mine.name() + ", because that erases whatever is in its area.");
        }
    }
}
