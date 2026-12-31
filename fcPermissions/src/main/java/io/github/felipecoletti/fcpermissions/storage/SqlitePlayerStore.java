package io.github.felipecoletti.fcpermissions.storage;

import io.github.felipecoletti.fcpermissions.domain.Assignments;
import io.github.felipecoletti.fcpermissions.domain.PermissionName;
import io.github.felipecoletti.fcpermissions.domain.PlayerStore;
import io.github.felipecoletti.libraries.storage.Database;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/** Players in a SQLite file. Not safe for use by several threads at once: {@code Access} takes care of that. */
public final class SqlitePlayerStore implements PlayerStore, AutoCloseable {
    private final Database database;

    public SqlitePlayerStore(Path file) {
        database = new Database(file,
                """
                CREATE TABLE IF NOT EXISTS player (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL UNIQUE COLLATE NOCASE
                ) STRICT
                """,
                """
                CREATE TABLE IF NOT EXISTS membership (
                    player TEXT NOT NULL,
                    "group" TEXT NOT NULL,
                    PRIMARY KEY (player, "group")
                ) STRICT
                """,
                """
                CREATE TABLE IF NOT EXISTS permission (
                    player TEXT NOT NULL,
                    name TEXT NOT NULL,
                    allowed INTEGER NOT NULL CHECK (allowed IN (0, 1)),
                    PRIMARY KEY (player, name)
                ) STRICT
                """);
    }

    @Override
    public void rename(UUID player, String name) {
        database.inTransaction(() -> {
            database.update("DELETE FROM player WHERE name = ? AND id <> ?", name, player.toString());

            return database.update("INSERT INTO player (id, name) VALUES (?, ?) "
                    + "ON CONFLICT (id) DO UPDATE SET name = excluded.name", player.toString(), name);
        });
    }

    @Override
    public Optional<UUID> findByName(String name) {
        return database.select("SELECT id FROM player WHERE name = ?", row -> UUID.fromString(row.getString(1)), name)
                .stream().findFirst();
    }

    @Override
    public Assignments load(UUID player) {
        Set<String> groups = Set.copyOf(database.select("SELECT \"group\" FROM membership WHERE player = ?",
                row -> row.getString(1), player.toString()));
        Map<PermissionName, Boolean> permissions = database.select(
                "SELECT name, allowed FROM permission WHERE player = ?",
                row -> Map.entry(new PermissionName(row.getString(1)), row.getBoolean(2)), player.toString())
                .stream().collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        return new Assignments(groups, permissions);
    }

    @Override
    public void addGroup(UUID player, String group) {
        database.update("INSERT INTO membership (player, \"group\") VALUES (?, ?)", player.toString(), group);
    }

    @Override
    public void removeGroup(UUID player, String group) {
        database.update("DELETE FROM membership WHERE player = ? AND \"group\" = ?", player.toString(), group);
    }

    @Override
    public void setPermission(UUID player, PermissionName permission, boolean allowed) {
        database.update("INSERT INTO permission (player, name, allowed) VALUES (?, ?, ?) "
                + "ON CONFLICT (player, name) DO UPDATE SET allowed = excluded.allowed",
                player.toString(), permission.text(), allowed ? 1 : 0);
    }

    @Override
    public void removePermission(UUID player, PermissionName permission) {
        database.update("DELETE FROM permission WHERE player = ? AND name = ?", player.toString(), permission.text());
    }

    @Override
    public Set<String> groupsInUse() {
        return Set.copyOf(database.select("SELECT DISTINCT \"group\" FROM membership", row -> row.getString(1)));
    }

    @Override
    public void close() {
        database.close();
    }
}
