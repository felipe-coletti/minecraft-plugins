package io.github.felipecoletti.fcrankup;

import io.github.felipecoletti.fcrankup.integrations.RankPlaceholders;
import io.github.felipecoletti.fcrankup.integrations.VaultServices;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The plugin as a player meets it, on a simulated server with a simulated economy and permission plugin. */
class RankUpPluginTest {
    private final FakeEconomy economy = new FakeEconomy();
    private final FakePermission permission = new FakePermission();
    private ServerMock server;
    private Plugin vault;
    private RankUpPlugin plugin;
    private PlayerMock alice;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        vault = MockBukkit.createMockPlugin("Vault");
        plugin = MockBukkit.load(RankUpPlugin.class);
        // After the plugin, as happens with an economy that starts later.
        server.getServicesManager().register(Economy.class, economy.asVault(), vault, ServicePriority.Normal);
        server.getServicesManager().register(Permission.class, permission, vault, ServicePriority.Normal);
        alice = server.addPlayer("Alice");
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void buysTheNextRankAndAnnouncesIt() {
        PlayerMock bob = server.addPlayer("Bob");
        economy.balance = 1500;
        alice.performCommand("rankup");
        assertEquals("You are now Miner.", message(alice));
        assertEquals("Alice is now Miner.", message(alice));
        assertEquals("Alice is now Miner.", message(bob));
        assertEquals(500, economy.balance);
        assertEquals(Set.of("miner"), permission.held);
    }

    @Test
    void saysWhatIsMissing() {
        economy.balance = 999;
        alice.performCommand("rankup");
        assertEquals("Miner costs $1000.0 and you have $999.0.", message(alice));
        assertEquals(999, economy.balance);
    }

    @Test
    void returnsTheMoneyWhenThePermissionPluginBreaks() {
        economy.balance = 1000;
        permission.broken = true;
        alice.performCommand("rankup");
        assertEquals("The promotion failed and you were not charged.", message(alice));
        assertEquals(1000, economy.balance);
    }

    @Test
    void listsTheRanksAndMarksTheCurrentOne() {
        permission.held.add("knight");
        alice.performCommand("ranks");
        assertEquals(
                List.of("Ranks", "- Novice", "- Miner: $1000.0", "- Knight (you)", "- King: $100000.0"),
                List.of(message(alice), message(alice), message(alice), message(alice), message(alice)));
    }

    @Test
    void placeholdersFollowTheRank() {
        RankPlaceholders placeholders = new RankPlaceholders(
                Settings.ladder(plugin.getConfig()),
                new VaultServices(server.getServicesManager(), plugin.getLogger()),
                "1");
        economy.balance = 999.99;
        assertEquals("Novice", placeholders.onRequest(alice, "rank"));
        assertEquals("Miner", placeholders.onRequest(alice, "next"));
        assertEquals("$1000.0", placeholders.onRequest(alice, "cost"));
        assertEquals("99", placeholders.onRequest(alice, "progress"));
        assertNull(placeholders.onRequest(alice, "unknown"));
        assertNull(placeholders.onRequest(null, "rank"));

        permission.held.add("king");
        assertEquals("King", placeholders.onRequest(alice, "rank"));
        assertEquals("", placeholders.onRequest(alice, "next"));
        assertEquals("100", placeholders.onRequest(alice, "progress"));
    }

    @Test
    void staysOnWhenTheServerHasWhatItNeeds() {
        finishLoading();
        assertTrue(plugin.isEnabled());
        assertEquals(List.of("king"), new VaultServices(server.getServicesManager(), plugin.getLogger())
                .unknownGroups(Settings.ladder(plugin.getConfig())));
    }

    @Test
    void turnsOffWithoutAnEconomy() {
        server.getServicesManager().unregister(Economy.class, server.getServicesManager().load(Economy.class));
        finishLoading();
        assertFalse(plugin.isEnabled());
    }

    @Test
    void turnsOffWithoutGroups() {
        permission.hasGroups = false;
        finishLoading();
        assertFalse(plugin.isEnabled());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "ranks: []",
        "ranks: [miner]",
        "ranks: [{group: miner, name: Miner}]",
        "ranks: [{group: miner, name: Miner, cost: lots}]",
        "ranks: [{group: miner, name: Miner, cost: -1}]",
        "ranks: [{group: miner, name: Miner, cost: .nan}]",
        "ranks: [{name: Miner, cost: 1}]"
    })
    void refusesInvalidRanks(String ranks) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("starting-rank: Novice\n" + ranks);
        assertThrows(IllegalArgumentException.class, () -> Settings.ladder(config));
    }

    private void finishLoading() {
        server.getPluginManager().callEvent(new ServerLoadEvent(ServerLoadEvent.LoadType.STARTUP));
    }

    private static String message(PlayerMock player) {
        return PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage());
    }
}
