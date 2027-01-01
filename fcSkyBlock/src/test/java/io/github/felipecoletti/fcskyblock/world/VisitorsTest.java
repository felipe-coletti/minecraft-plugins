package io.github.felipecoletti.fcskyblock.world;

import io.github.felipecoletti.fcskyblock.domain.Growth;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import io.github.felipecoletti.fcskyblock.domain.Rules;
import io.github.felipecoletti.fcskyblock.storage.SqliteIslandStore;
import net.kyori.adventure.text.Component;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisitorsTest {
    private static final Clock CLOCK = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);
    private static final Rules RULES = new Rules(new Growth(1, 3, BigDecimal.TEN, BigDecimal.ONE), 2, Duration.ZERO);

    @TempDir
    private Path folder;
    private World skyblock;
    private World other;
    private SqliteIslandStore store;
    private Islands islands;
    private Visitors visitors;
    private PlayerMock alice;
    private PlayerMock bob;

    @BeforeEach
    void startServer() {
        ServerMock server = MockBukkit.mock();
        other = server.addSimpleWorld("world");
        skyblock = server.addSimpleWorld("skyblock");
        store = new SqliteIslandStore(folder.resolve("islands.db"));
        islands = new Islands(store, RULES, CLOCK);
        visitors = new Visitors(skyblock, islands);
        alice = server.addPlayer("Alice");
        bob = server.addPlayer("Bob");
        islands.create(alice.getUniqueId());
    }

    @AfterEach
    void stopServer() {
        store.close();
        MockBukkit.unmock();
    }

    @Test
    void knowsWhoIsVisiting() {
        alice.setLocation(new Location(skyblock, 8, 64, 8));
        bob.setLocation(new Location(other, 8, 64, 8));
        assertEquals(List.of(), visitors.of(islands.of(alice.getUniqueId()).orElseThrow()));
        bob.setLocation(new Location(skyblock, 30, 64, 8));
        assertEquals(List.of(bob), visitors.of(islands.of(alice.getUniqueId()).orElseThrow()));
    }

    @Test
    void onlyAVisitorKeepsEverythingWhenTheyDie() {
        // Beyond the border of the island, where who falls from it may be.
        assertTrue(keepsEverything(bob, new Location(skyblock, 30, 64, 8)));
        assertFalse(keepsEverything(alice, new Location(skyblock, 30, 64, 8)));
        assertFalse(keepsEverything(bob, new Location(other, 8, 64, 8)));
        // Nobody's place.
        assertFalse(keepsEverything(bob, new Location(skyblock, 5000, 64, 8)));
    }

    private boolean keepsEverything(PlayerMock player, Location place) {
        player.setLocation(place);
        List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Material.DIAMOND)));
        PlayerDeathEvent event = new PlayerDeathEvent(player, DamageSource.builder(DamageType.LAVA).build(), drops, 5,
                Component.empty(), false);
        visitors.onDeath(event);
        assertEquals(event.getKeepInventory(), drops.isEmpty(), "never both kept and dropped");
        assertEquals(event.getKeepInventory(), event.getKeepLevel() && event.getDroppedExp() == 0);

        return event.getKeepInventory();
    }
}
