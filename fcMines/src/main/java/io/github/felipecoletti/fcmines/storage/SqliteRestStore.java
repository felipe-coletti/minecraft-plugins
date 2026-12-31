package io.github.felipecoletti.fcmines.storage;

import io.github.felipecoletti.fcmines.domain.Place;
import io.github.felipecoletti.fcmines.domain.Rest;
import io.github.felipecoletti.fcmines.domain.RestStore;
import io.github.felipecoletti.libraries.storage.Database;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

/** Ores to bring back in a SQLite file. */
public final class SqliteRestStore implements RestStore, AutoCloseable {
    private final Database database;

    public SqliteRestStore(Path file) {
        database = new Database(file, """
                CREATE TABLE IF NOT EXISTS rest (
                    world TEXT NOT NULL,
                    x INTEGER NOT NULL,
                    y INTEGER NOT NULL,
                    z INTEGER NOT NULL,
                    ore TEXT NOT NULL,
                    meanwhile TEXT NOT NULL,
                    until INTEGER NOT NULL,
                    PRIMARY KEY (world, x, y, z)
                ) STRICT
                """);
    }

    @Override
    public List<Rest> load() {
        return database.select("SELECT world, x, y, z, ore, meanwhile, until FROM rest", row -> new Rest(
                new Place(row.getString(1), row.getInt(2), row.getInt(3), row.getInt(4)),
                row.getString(5), row.getString(6), Instant.ofEpochMilli(row.getLong(7))));
    }

    @Override
    public void save(Rest rest) {
        Place place = rest.place();
        database.update("INSERT INTO rest (world, x, y, z, ore, meanwhile, until) VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT (world, x, y, z) DO UPDATE SET ore = excluded.ore, meanwhile = excluded.meanwhile, "
                + "until = excluded.until", place.world(), place.x(), place.y(), place.z(), rest.ore(),
                rest.meanwhile(), rest.until().toEpochMilli());
    }

    @Override
    public void delete(Place place) {
        database.update("DELETE FROM rest WHERE world = ? AND x = ? AND y = ? AND z = ?",
                place.world(), place.x(), place.y(), place.z());
    }

    @Override
    public void close() {
        database.close();
    }
}
