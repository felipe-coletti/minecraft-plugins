package io.github.felipecoletti.fcminesclassic.storage;

import io.github.felipecoletti.fcminesclassic.domain.Approvals;
import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.storage.Database;

import java.nio.file.Path;

/** Approvals in a SQLite file. */
public final class SqliteApprovals implements Approvals, AutoCloseable {
    private final Database database;

    public SqliteApprovals(Path file) {
        database = new Database(file, """
                CREATE TABLE IF NOT EXISTS approval (
                    mine TEXT PRIMARY KEY,
                    world TEXT NOT NULL,
                    corners TEXT NOT NULL
                ) STRICT
                """);
    }

    @Override
    public boolean isApproved(String mine, Area area) {
        return !database.select("SELECT 1 FROM approval WHERE mine = ? AND world = ? AND corners = ?",
                row -> true, mine, area.world(), corners(area)).isEmpty();
    }

    @Override
    public void approve(String mine, Area area) {
        database.update("INSERT INTO approval (mine, world, corners) VALUES (?, ?, ?) "
                + "ON CONFLICT (mine) DO UPDATE SET world = excluded.world, corners = excluded.corners",
                mine, area.world(), corners(area));
    }

    @Override
    public void close() {
        database.close();
    }

    private static String corners(Area area) {
        return "%d %d %d %d %d %d".formatted(
                area.minX(), area.minY(), area.minZ(), area.maxX(), area.maxY(), area.maxZ());
    }
}
