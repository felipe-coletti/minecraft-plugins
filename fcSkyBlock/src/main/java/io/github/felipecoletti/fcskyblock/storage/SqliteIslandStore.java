package io.github.felipecoletti.fcskyblock.storage;

import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.IslandStore;
import io.github.felipecoletti.fcskyblock.domain.Plot;
import io.github.felipecoletti.libraries.storage.Database;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Islands in a SQLite file. */
public final class SqliteIslandStore implements IslandStore, AutoCloseable {
    private final Database database;

    public SqliteIslandStore(Path file) {
        database = new Database(file,
                // AUTOINCREMENT never gives a number twice, not even that of a deleted island.
                """
                CREATE TABLE IF NOT EXISTS island (
                    number INTEGER PRIMARY KEY AUTOINCREMENT,
                    owner TEXT NOT NULL UNIQUE
                ) STRICT
                """,
                """
                CREATE TABLE IF NOT EXISTS member (
                    player TEXT PRIMARY KEY,
                    island INTEGER NOT NULL REFERENCES island (number) ON DELETE CASCADE
                ) STRICT
                """,
                """
                CREATE TABLE IF NOT EXISTS creation (
                    player TEXT PRIMARY KEY,
                    seconds INTEGER NOT NULL
                ) STRICT
                """,
                """
                CREATE TABLE IF NOT EXISTS plot (
                    island INTEGER NOT NULL REFERENCES island (number) ON DELETE CASCADE,
                    x INTEGER NOT NULL,
                    z INTEGER NOT NULL,
                    PRIMARY KEY (island, x, z)
                ) STRICT
                """,
                // A table and not a column of island, so a file from before visits needs no change.
                """
                CREATE TABLE IF NOT EXISTS closed (
                    island INTEGER PRIMARY KEY REFERENCES island (number) ON DELETE CASCADE
                ) STRICT
                """);
    }

    @Override
    public List<Island> load() {
        var members = database.select("SELECT island, player FROM member",
                        row -> new Member(row.getLong(1), UUID.fromString(row.getString(2))))
                .stream()
                .collect(Collectors.groupingBy(Member::island,
                        Collectors.mapping(Member::player, Collectors.toSet())));
        var plots = database.select("SELECT island, x, z FROM plot",
                        row -> new Bought(row.getLong(1), new Plot(row.getInt(2), row.getInt(3))))
                .stream()
                .collect(Collectors.groupingBy(Bought::island,
                        Collectors.mapping(Bought::plot, Collectors.toSet())));

        Set<Long> closed = Set.copyOf(database.select("SELECT island FROM closed", row -> row.getLong(1)));

        return database.select("SELECT number, owner FROM island", row -> new Island(row.getLong(1),
                UUID.fromString(row.getString(2)), members.getOrDefault(row.getLong(1), Set.of()),
                plots.getOrDefault(row.getLong(1), Set.of()), !closed.contains(row.getLong(1))));
    }

    @Override
    public Island create(UUID owner, Instant when) {
        return database.inTransaction(() -> {
            database.update("INSERT INTO creation (player, seconds) VALUES (?, ?) "
                    + "ON CONFLICT (player) DO UPDATE SET seconds = excluded.seconds",
                    owner.toString(), when.getEpochSecond());

            return database.select("INSERT INTO island (owner) VALUES (?) RETURNING number",
                    row -> new Island(row.getLong(1), owner, Set.of(), Set.of(), true), owner.toString()).getFirst();
        });
    }

    @Override
    public Optional<Instant> lastCreation(UUID player) {
        return database.select("SELECT seconds FROM creation WHERE player = ?",
                row -> Instant.ofEpochSecond(row.getLong(1)), player.toString()).stream().findFirst();
    }

    @Override
    public void addMember(long island, UUID player) {
        database.update("INSERT INTO member (player, island) VALUES (?, ?)", player.toString(), island);
    }

    @Override
    public void removeMember(UUID player) {
        database.update("DELETE FROM member WHERE player = ?", player.toString());
    }

    @Override
    public void addPlot(long island, Plot plot) {
        database.update("INSERT INTO plot (island, x, z) VALUES (?, ?, ?)", island, plot.x(), plot.z());
    }

    @Override
    public void setOpen(long island, boolean open) {
        database.update(open
                ? "DELETE FROM closed WHERE island = ?"
                : "INSERT INTO closed (island) VALUES (?) ON CONFLICT DO NOTHING", island);
    }

    @Override
    public void delete(long island) {
        database.update("DELETE FROM island WHERE number = ?", island);
    }

    @Override
    public void undoCreation(Island island) {
        database.inTransaction(() -> {
            database.update("DELETE FROM creation WHERE player = ?", island.owner().toString());

            return database.update("DELETE FROM island WHERE number = ?", island.number());
        });
    }

    @Override
    public void close() {
        database.close();
    }

    private record Member(long island, UUID player) {
    }

    private record Bought(long island, Plot plot) {
    }
}
