package io.github.felipecoletti.fceconomy;

import io.github.felipecoletti.fceconomy.domain.Money;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse.ResponseType;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.MessageTarget;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The plugin as a player and as another plugin meet it, on a simulated server. */
class EconomyPluginTest {
    private ServerMock server;
    private Economy vault;
    private PlayerMock alice;
    private PlayerMock bob;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        MockBukkit.createMockPlugin("Vault");
        MockBukkit.load(EconomyPlugin.class);
        vault = server.getServicesManager().load(Economy.class);
        alice = server.addPlayer("Alice");
        bob = server.addPlayer("Bob");
        vault.depositPlayer(alice, 100);
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void paysAndTellsBoth() {
        alice.performCommand("pay bob 30.50");
        assertEquals("You paid $30.50 to bob.", message(alice));
        assertEquals("You received $30.50 from Alice.", message(bob));
        assertEquals(69.5, vault.getBalance(alice));
        assertEquals(30.5, vault.getBalance(bob));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "pay Bob 100.01|Not enough money.",
        "pay Bob 0|\"0\" is not a valid amount. Write it like 1500 or 1500.50.",
        "pay Bob -5|\"-5\" is not a valid amount. Write it like 1500 or 1500.50.",
        "pay Alice 5|You can't pay yourself.",
        "pay <red>x 5|<red>x has never joined this server."
    })
    void refusesAPaymentAndSaysWhy(String command, String reason) {
        alice.performCommand(command);
        assertEquals(reason, message(alice));
        assertEquals(100, vault.getBalance(alice));
        assertEquals(0, vault.getBalance(bob));
    }

    @Test
    void showsBalances() {
        alice.performCommand("money");
        assertEquals("Balance: $100.00", message(alice));
        alice.performCommand("money Bob");
        assertEquals("Balance of Bob: $0.00", message(alice));
        alice.performCommand("baltop");
        assertEquals("Richest players", message(alice));
        assertEquals("1. Alice: $100.00", message(alice));
        assertEquals("2. Bob: $0.00", message(alice));
    }

    @Test
    void onlyOperatorsChangeBalances() {
        alice.performCommand("eco give Alice 1000");
        assertEquals(100, vault.getBalance(alice));

        alice.setOp(true);
        alice.performCommand("eco give Alice 1000");
        assertEquals(1100, vault.getBalance(alice));
        alice.performCommand("eco take Alice 100");
        assertEquals(1000, vault.getBalance(alice));
        alice.performCommand("eco set Alice 5");
        assertEquals(5, vault.getBalance(alice));
    }

    @Test
    void vaultReportsWhatHappened() {
        assertEquals(ResponseType.SUCCESS, vault.withdrawPlayer(alice, 40).type);
        assertEquals(ResponseType.FAILURE, vault.withdrawPlayer(alice, 60.01).type);
        assertEquals(ResponseType.FAILURE, vault.withdrawPlayer(alice, -1).type);
        assertEquals(ResponseType.FAILURE, vault.depositPlayer(alice, Double.NaN).type);
        assertEquals(60, vault.getBalance(alice));
        assertTrue(vault.has(alice, 60));
        assertFalse(vault.has(alice, 60.01));
        assertFalse(vault.has(alice, -1));
        assertEquals(ResponseType.NOT_IMPLEMENTED, vault.createBank("bank", alice).type);
    }

    @Test
    void writesMoneyInTheChosenLocale() {
        Currency real = new Currency("R$ ", "real", "reais", Locale.forLanguageTag("pt-BR"));
        assertEquals("R$ 1.234,50", real.format(new Money(123450)));
    }

    @ParameterizedTest
    @CsvSource({"starting-balance,-1", "starting-balance,lots", "top-size,0", "currency.locale,not_a_locale"})
    void refusesAnInvalidSetting(String option, String value) {
        YamlConfiguration config = new YamlConfiguration();
        config.set("starting-balance", 0);
        config.set("top-size", 10);
        config.set("currency.locale", "en-US");
        Settings.read(config);

        config.set(option, value);
        String reason = assertThrows(IllegalArgumentException.class, () -> Settings.read(config)).getMessage();
        assertTrue(reason.startsWith(option), reason);
    }

    private static String message(MessageTarget target) {
        return PlainTextComponentSerializer.plainText().serialize(target.nextComponentMessage());
    }
}
