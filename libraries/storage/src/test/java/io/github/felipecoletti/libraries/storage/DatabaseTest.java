package io.github.felipecoletti.libraries.storage;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DatabaseTest {
    private static final String SCHEMA = "CREATE TABLE IF NOT EXISTS word (text TEXT PRIMARY KEY) STRICT";

    @TempDir
    private Path folder;
    private Database database;

    @BeforeEach
    void open() {
        database = new Database(folder.resolve("words.db"), SCHEMA);
    }

    @AfterEach
    void close() {
        database.close();
    }

    @Test
    void keepsWhatWasWritten() {
        assertEquals(1, database.update("INSERT INTO word VALUES (?)", "a'; DROP TABLE word"));
        close();
        open();
        assertEquals(List.of("a'; DROP TABLE word"), words());
    }

    @Test
    void aTransactionThatFailsChangesNothing() {
        assertThrows(StorageException.class, () -> database.inTransaction(() -> {
            database.update("INSERT INTO word VALUES (?)", "a");
            return database.update("INSERT INTO word VALUES (?)", "a");
        }));
        assertThrows(IllegalStateException.class, () -> database.inTransaction(() -> {
            database.update("INSERT INTO word VALUES (?)", "b");
            throw new IllegalStateException();
        }));
        assertEquals(List.of(), words());
    }

    @Test
    void worksAfterATransactionFailed() {
        assertThrows(StorageException.class, () -> database.inTransaction(() -> database.update("not SQL")));
        assertEquals(1, database.inTransaction(() -> database.update("INSERT INTO word VALUES (?)", "a")));
        assertEquals(List.of("a"), words());
    }

    @Test
    void refusesATransactionInsideAnother() {
        assertThrows(IllegalStateException.class,
                () -> database.inTransaction(() -> database.inTransaction(() -> 1)));
    }

    private List<String> words() {
        return database.select("SELECT text FROM word", row -> row.getString(1));
    }
}
