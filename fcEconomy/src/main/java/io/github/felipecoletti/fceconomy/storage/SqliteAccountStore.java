package io.github.felipecoletti.fceconomy.storage;

import io.github.felipecoletti.fceconomy.domain.AccountStore;
import io.github.felipecoletti.fceconomy.domain.Money;
import io.github.felipecoletti.fceconomy.domain.RankedAccount;
import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Accounts in a SQLite file. Not safe for use by several threads at once: {@code Bank} takes care of that. */
public final class SqliteAccountStore implements AccountStore, AutoCloseable {
    private final Connection connection;

    public SqliteAccountStore(Path file) {
        SQLiteConfig config = new SQLiteConfig();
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
            statement.execute("""
                    CREATE TABLE IF NOT EXISTS account (
                        id TEXT PRIMARY KEY,
                        name TEXT UNIQUE COLLATE NOCASE,
                        cents INTEGER NOT NULL CHECK (cents >= 0)
                    ) STRICT
                    """);
            statement.execute("CREATE INDEX IF NOT EXISTS account_cents ON account (cents)");
        } catch (SQLException exception) {
            close();
            throw new StorageException(exception);
        }
    }

    @Override
    public boolean create(UUID id, Money balance) {
        try (PreparedStatement insert = connection.prepareStatement(
                "INSERT INTO account (id, cents) VALUES (?, ?) ON CONFLICT (id) DO NOTHING")) {
            insert.setString(1, id.toString());
            insert.setLong(2, balance.cents());

            return insert.executeUpdate() == 1;
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    @Override
    public void rename(UUID id, String name) {
        inTransaction(() -> {
            try (PreparedStatement release = connection.prepareStatement(
                    "UPDATE account SET name = NULL WHERE name = ? AND id <> ?");
                 PreparedStatement take = connection.prepareStatement(
                         "UPDATE account SET name = ? WHERE id = ?")) {
                release.setString(1, name);
                release.setString(2, id.toString());
                release.executeUpdate();
                take.setString(1, name);
                take.setString(2, id.toString());
                take.executeUpdate();
            }
        });
    }

    @Override
    public Optional<UUID> findByName(String name) {
        try (PreparedStatement select = connection.prepareStatement("SELECT id FROM account WHERE name = ?")) {
            select.setString(1, name);

            try (ResultSet row = select.executeQuery()) {
                return row.next() ? Optional.of(UUID.fromString(row.getString(1))) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    @Override
    public Optional<Money> balance(UUID id) {
        try (PreparedStatement select = connection.prepareStatement("SELECT cents FROM account WHERE id = ?")) {
            select.setString(1, id.toString());

            try (ResultSet row = select.executeQuery()) {
                return row.next() ? Optional.of(new Money(row.getLong(1))) : Optional.empty();
            }
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    @Override
    public void save(Map<UUID, Money> balances) {
        inTransaction(() -> {
            try (PreparedStatement update = connection.prepareStatement(
                    "UPDATE account SET cents = ? WHERE id = ?")) {
                for (Map.Entry<UUID, Money> entry : balances.entrySet()) {
                    update.setLong(1, entry.getValue().cents());
                    update.setString(2, entry.getKey().toString());

                    if (update.executeUpdate() != 1) {
                        throw new SQLException("No account " + entry.getKey());
                    }
                }
            }
        });
    }

    @Override
    public List<RankedAccount> richest(int limit) {
        try (PreparedStatement select = connection.prepareStatement(
                "SELECT name, cents FROM account WHERE name IS NOT NULL ORDER BY cents DESC, name LIMIT ?")) {
            select.setInt(1, limit);

            try (ResultSet row = select.executeQuery()) {
                List<RankedAccount> accounts = new ArrayList<>();

                while (row.next()) {
                    accounts.add(new RankedAccount(row.getString(1), new Money(row.getLong(2))));
                }

                return List.copyOf(accounts);
            }
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    private void inTransaction(Work work) {
        try {
            connection.setAutoCommit(false);

            try {
                work.run();
                connection.commit();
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
    private interface Work {
        void run() throws SQLException;
    }
}
