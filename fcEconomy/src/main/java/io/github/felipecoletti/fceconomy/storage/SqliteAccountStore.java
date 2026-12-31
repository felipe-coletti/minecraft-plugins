package io.github.felipecoletti.fceconomy.storage;

import io.github.felipecoletti.fceconomy.domain.AccountStore;
import io.github.felipecoletti.fceconomy.domain.Money;
import io.github.felipecoletti.fceconomy.domain.RankedAccount;
import io.github.felipecoletti.libraries.storage.Database;
import io.github.felipecoletti.libraries.storage.StorageException;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Accounts in a SQLite file. Not safe for use by several threads at once: {@code Bank} takes care of that. */
public final class SqliteAccountStore implements AccountStore, AutoCloseable {
    private final Database database;

    public SqliteAccountStore(Path file) {
        database = new Database(file,
                """
                CREATE TABLE IF NOT EXISTS account (
                    id TEXT PRIMARY KEY,
                    name TEXT UNIQUE COLLATE NOCASE,
                    cents INTEGER NOT NULL CHECK (cents >= 0)
                ) STRICT
                """,
                "CREATE INDEX IF NOT EXISTS account_cents ON account (cents)");
    }

    @Override
    public boolean create(UUID id, Money balance) {
        return database.update("INSERT INTO account (id, cents) VALUES (?, ?) ON CONFLICT (id) DO NOTHING",
                id.toString(), balance.cents()) == 1;
    }

    @Override
    public void rename(UUID id, String name) {
        database.inTransaction(() -> {
            database.update("UPDATE account SET name = NULL WHERE name = ? AND id <> ?", name, id.toString());

            return database.update("UPDATE account SET name = ? WHERE id = ?", name, id.toString());
        });
    }

    @Override
    public Optional<UUID> findByName(String name) {
        return database.select("SELECT id FROM account WHERE name = ?", row -> UUID.fromString(row.getString(1)), name)
                .stream().findFirst();
    }

    @Override
    public Optional<Money> balance(UUID id) {
        return database.select("SELECT cents FROM account WHERE id = ?", row -> new Money(row.getLong(1)),
                id.toString()).stream().findFirst();
    }

    @Override
    public void save(Map<UUID, Money> balances) {
        database.inTransaction(() -> {
            balances.forEach((id, balance) -> {
                if (database.update("UPDATE account SET cents = ? WHERE id = ?", balance.cents(), id.toString()) != 1) {
                    throw new StorageException("No account " + id);
                }
            });

            return balances;
        });
    }

    @Override
    public List<RankedAccount> richest(int limit) {
        return database.select(
                "SELECT name, cents FROM account WHERE name IS NOT NULL ORDER BY cents DESC, name LIMIT ?",
                row -> new RankedAccount(row.getString(1), new Money(row.getLong(2))), limit);
    }

    @Override
    public void close() {
        database.close();
    }
}
