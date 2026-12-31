package io.github.felipecoletti.fcskyblock.storage;

import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.IslandStore;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Islands in a SQLite file. */
public final class SqliteIslandStore implements IslandStore, AutoCloseable {
    private final Connection connection;

    public SqliteIslandStore(Path file) {
        SQLiteConfig config = new SQLiteConfig();
        config.enforceForeignKeys(true);
        // Writes don't wait for the disk, so they can run on the server's main thread. A crash of the server loses
        // nothing; a power cut may lose the last changes, but never half of one.
        config.setJournalMode(SQLiteConfig.JournalMode.WAL);
        config.setSynchronous(SQLiteConfig.SynchronousMode.NORMAL);

        SQLiteDataSource source = new SQLiteDataSource(config);
        source.setUrl("jdbc:sqlite:" + file);

        try {
            connection = source.getConnection();
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }

        try (Statement statement = connection.createStatement()) {
            // AUTOINCREMENT never gives a number twice, not even that of a deleted island.
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS island (
                        number INTEGER PRIMARY KEY AUTOINCREMENT,
                        owner TEXT NOT NULL UNIQUE
                    ) STRICT
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS member (
                        player TEXT PRIMARY KEY,
                        island INTEGER NOT NULL REFERENCES island (number) ON DELETE CASCADE
                    ) STRICT
                    """);
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS creation (
                        player TEXT PRIMARY KEY,
                        seconds INTEGER NOT NULL
                    ) STRICT
                    """);
        } catch (SQLException exception) {
            close();
            throw new StorageException(exception);
        }
    }

    @Override
    public List<Island> load() {
        try (Statement statement = connection.createStatement()) {
            Map<Long, Set<UUID>> members = new HashMap<>();

            try (ResultSet row = statement.executeQuery("SELECT island, player FROM member")) {
                while (row.next()) {
                    members.computeIfAbsent(row.getLong(1), number -> new HashSet<>())
                            .add(UUID.fromString(row.getString(2)));
                }
            }

            List<Island> islands = new ArrayList<>();

            try (ResultSet row = statement.executeQuery("SELECT number, owner FROM island")) {
                while (row.next()) {
                    long number = row.getLong(1);
                    islands.add(new Island(number, UUID.fromString(row.getString(2)),
                            members.getOrDefault(number, Set.of())));
                }
            }

            return islands;
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    @Override
    public Island create(UUID owner, Instant when) {
        return inTransaction(() -> {
            update("INSERT INTO creation (player, seconds) VALUES (?, ?) "
                    + "ON CONFLICT (player) DO UPDATE SET seconds = excluded.seconds",
                    owner.toString(), when.getEpochSecond());

            try (PreparedStatement insert = connection.prepareStatement(
                    "INSERT INTO island (owner) VALUES (?) RETURNING number")) {
                insert.setString(1, owner.toString());

                try (ResultSet row = insert.executeQuery()) {
                    row.next();

                    return new Island(row.getLong(1), owner, Set.of());
                }
            }
        });
    }

    @Override
    public Optional<Instant> lastCreation(UUID player) {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT seconds FROM creation WHERE player = ?")) {
            select.setString(1, player.toString());

            try (ResultSet row = select.executeQuery()) {
                return row.next() ? Optional.of(Instant.ofEpochSecond(row.getLong(1))) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    @Override
    public void addMember(long island, UUID player) {
        inTransaction(() -> update("INSERT INTO member (player, island) VALUES (?, ?)", player.toString(), island));
    }

    @Override
    public void removeMember(UUID player) {
        inTransaction(() -> update("DELETE FROM member WHERE player = ?", player.toString()));
    }

    @Override
    public void delete(long island) {
        inTransaction(() -> update("DELETE FROM island WHERE number = ?", island));
    }

    @Override
    public void undoCreation(Island island) {
        inTransaction(() -> {
            update("DELETE FROM creation WHERE player = ?", island.owner().toString());

            return update("DELETE FROM island WHERE number = ?", island.number());
        });
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    private int update(String sql, Object... values) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < values.length; index++) {
                statement.setObject(index + 1, values[index]);
            }

            return statement.executeUpdate();
        }
    }

    private <T> T inTransaction(Work<T> work) {
        try {
            connection.setAutoCommit(false);

            try {
                T result = work.run();
                connection.commit();

                return result;
            } catch (SQLException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    @FunctionalInterface
    private interface Work<T> {
        T run() throws SQLException;
    }
}
