package io.github.felipecoletti.libraries.storage;

import org.sqlite.SQLiteConfig;
import org.sqlite.SQLiteDataSource;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * A SQLite file. What a method did is written by the time it returns; one that fails throws a
 * {@link StorageException}.
 *
 * <p>Not safe for use by several threads at once.
 */
public final class Database implements AutoCloseable {
    private final Connection connection;

    /** Opens the file, creating it if needed, and runs the statements that create its tables. */
    public Database(Path file, String... schema) {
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

        try {
            for (String statement : schema) {
                update(statement);
            }
        } catch (StorageException exception) {
            close();
            throw exception;
        }
    }

    /** Runs a statement with a value for each {@code ?} and returns how many rows it changed. */
    public int update(String sql, Object... values) {
        try (PreparedStatement statement = prepare(sql, values)) {
            return statement.executeUpdate();
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    /** Runs a statement with a value for each {@code ?} and reads every row it returns. */
    public <T> List<T> select(String sql, Reader<T> reader, Object... values) {
        try (PreparedStatement statement = prepare(sql, values); ResultSet row = statement.executeQuery()) {
            List<T> rows = new ArrayList<>();

            while (row.next()) {
                rows.add(reader.read(row));
            }

            return List.copyOf(rows);
        } catch (SQLException exception) {
            throw new StorageException(exception);
        }
    }

    /** Runs work whose changes are all kept or, if it throws, all undone. One can't run inside another. */
    public <T> T inTransaction(Supplier<T> work) {
        try {
            if (!connection.getAutoCommit()) {
                throw new IllegalStateException("There is already a transaction");
            }

            connection.setAutoCommit(false);

            try {
                T result = work.get();
                connection.commit();

                return result;
            } catch (SQLException | RuntimeException exception) {
                connection.rollback();
                throw exception;
            } finally {
                connection.setAutoCommit(true);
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

    private PreparedStatement prepare(String sql, Object... values) throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);

        try {
            for (int index = 0; index < values.length; index++) {
                statement.setObject(index + 1, values[index]);
            }
        } catch (SQLException exception) {
            statement.close();
            throw exception;
        }

        return statement;
    }

    /** Reads the row that the result is at. */
    @FunctionalInterface
    public interface Reader<T> {
        T read(ResultSet row) throws SQLException;
    }
}
