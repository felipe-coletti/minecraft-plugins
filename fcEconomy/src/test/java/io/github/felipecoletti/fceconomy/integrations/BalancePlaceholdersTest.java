package io.github.felipecoletti.fceconomy.integrations;

import io.github.felipecoletti.fceconomy.Currency;
import io.github.felipecoletti.fceconomy.domain.Bank;
import io.github.felipecoletti.fceconomy.domain.Money;
import io.github.felipecoletti.fceconomy.storage.SqliteAccountStore;
import org.bukkit.OfflinePlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

import java.nio.file.Path;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BalancePlaceholdersTest {
    @TempDir
    private Path folder;

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void answersOnlyWhatItKnows() {
        OfflinePlayer player = MockBukkit.mock().addPlayer("Alice");
        Currency dollar = new Currency("$", "dollar", "dollars", Locale.US);

        try (SqliteAccountStore store = new SqliteAccountStore(folder.resolve("accounts.db"))) {
            Bank bank = new Bank(store, new Money(123450));
            BalancePlaceholders placeholders = new BalancePlaceholders(bank, dollar, "1");
            assertEquals("0.00", placeholders.onRequest(player, "balance"));

            bank.open(player.getUniqueId());
            assertEquals("1234.50", placeholders.onRequest(player, "balance"));
            assertEquals("$1,234.50", placeholders.onRequest(player, "balance_formatted"));
            assertNull(placeholders.onRequest(player, "debt"));
            assertNull(placeholders.onRequest(null, "balance"));
        }
    }
}
