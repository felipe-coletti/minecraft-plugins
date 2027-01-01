package io.github.felipecoletti.libraries.mines;

import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.places.Place;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Zombie;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.util.Collection;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MonsterSpawnerTest {
    private static final Area AREA = new Area("w", 0, 5, 0, 30, 12, 30);

    private ServerMock server;
    private WorldMock world;
    private PlayerMock alice;
    private Mines<Cave> mines = mines(new Monsters(List.of("zombie"), 3));
    private MonsterSpawner<Cave> spawner;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        // Solid up to the height of 4.
        world = new WorldMock(Material.STONE, 4);
        world.setName("w");
        server.addWorld(world);

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                world.loadChunk(x, z);
            }
        }

        alice = server.addPlayer("Alice");
        alice.setGameMode(GameMode.SURVIVAL);
        spawner = new MonsterSpawner<>(server, () -> mines, new SplittableRandom(1));
        server.getPluginManager().registerEvents(spawner, MockBukkit.createMockPlugin());
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void bringsMonstersUpToTheLimitNearWhoIsInTheMine() {
        alice.setLocation(new Location(world, 40, 5, 40));
        run(20);
        assertEquals(0, zombies().size());

        alice.setLocation(new Location(world, 5, 5, 5));
        run(6);
        assertEquals(3, zombies().size());

        for (Zombie zombie : zombies()) {
            Location place = zombie.getLocation();
            assertTrue(AREA.contains("w", place.getBlockX(), place.getBlockY(), place.getBlockZ()));
            assertEquals(5, place.getBlockY(), "on the ground");
            assertTrue(place.distance(alice.getLocation()) >= 8);
        }
    }

    @Test
    void nobodyInCreativeModeBringsMonsters() {
        alice.setLocation(new Location(world, 5, 5, 5));
        alice.setGameMode(GameMode.CREATIVE);
        run(20);
        assertEquals(0, zombies().size());
    }

    @Test
    void takesAwayWhoLeavesTheMineAndAllWhenItHasNoMonsters() {
        alice.setLocation(new Location(world, 5, 5, 5));
        run(50);
        Entity first = zombies().iterator().next();
        first.teleport(new Location(world, 40, 5, 40));
        spawner.run();
        assertTrue(first.isDead());

        mines = mines(Monsters.NONE);
        spawner.run();
        assertEquals(0, zombies().size());
    }

    @Test
    void theGameBringsNoMonstersToAMine() {
        LivingEntity zombie = world.spawn(new Location(world, 5, 5, 5), Zombie.class);
        assertFalse(new CreatureSpawnEvent(zombie, SpawnReason.NATURAL).callEvent());
        assertTrue(new CreatureSpawnEvent(zombie, SpawnReason.SPAWNER_EGG).callEvent());
        zombie.teleport(new Location(world, 40, 5, 40));
        assertTrue(new CreatureSpawnEvent(zombie, SpawnReason.NATURAL).callEvent());
    }

    private void run(int times) {
        for (int time = 0; time < times; time++) {
            spawner.run();
        }
    }

    private Collection<Zombie> zombies() {
        return world.getEntitiesByClass(Zombie.class);
    }

    private static Mines<Cave> mines(Monsters monsters) {
        return new Mines<>(List.of(new Cave("cave", AREA, new Place("w", 5, 5, 5, 0, 0), monsters)));
    }

    private record Cave(String name, Area area, Place arrival, Monsters monsters) implements Mine {
    }
}
