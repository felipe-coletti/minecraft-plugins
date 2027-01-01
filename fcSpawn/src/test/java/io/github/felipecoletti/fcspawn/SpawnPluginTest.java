package io.github.felipecoletti.fcspawn;

import io.papermc.paper.event.player.AsyncPlayerSpawnLocationEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerRespawnEvent.RespawnReason;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpawnPluginTest {
    @TempDir
    private Path folder;
    private ServerMock server;
    private WorldMock world;
    private SpawnPlugin plugin;
    private PlayerMock alice;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("yes");
        plugin = MockBukkit.load(SpawnPlugin.class);
        alice = server.addPlayer("Alice");
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void changesNothingUntilItIsSet() {
        Location elsewhere = new Location(world, 1, 2, 3);
        assertEquals(elsewhere, join(true, elsewhere));
        assertEquals(elsewhere, respawn(false, elsewhere));
        alice.performCommand("spawn");
        assertEquals("There is no spawn yet.", message());
    }

    @Test
    void whoIsNewAndWhoDiesComesToTheSpawn() throws IOException {
        Location spawn = setSpawn();
        Location elsewhere = new Location(world, 1, 2, 3);
        assertEquals(spawn, join(true, elsewhere));
        assertEquals(elsewhere, join(false, elsewhere));
        assertEquals(spawn, respawn(false, elsewhere));
        assertEquals(elsewhere, respawn(true, elsewhere));

        // A world with a name that YAML would read as something else.
        assertEquals(Optional.of(Spawn.at(spawn)), new SpawnFile(file()).spawn());
    }

    @Test
    void mayBringEveryoneWhoJoins() throws IOException {
        SpawnFile file = new SpawnFile(folder.resolve("spawn.yml"));
        Location spawn = new Location(world, 5, 6, 7);
        file.set(Spawn.at(spawn));
        AsyncPlayerSpawnLocationEvent event = new AsyncPlayerSpawnLocationEvent(null, new Location(world, 1, 2, 3),
                false);
        new Entrance(server, file, true).onJoin(event);
        assertEquals(spawn, event.getSpawnLocation());
    }

    @Test
    void aSpawnInAWorldThatIsGoneIsIgnored() throws IOException {
        SpawnFile file = new SpawnFile(folder.resolve("spawn.yml"));
        file.set(new Spawn("gone", 1, 2, 3, 0, 0));
        assertEquals(Optional.empty(), file.spawn().orElseThrow().in(server));
    }

    @Test
    void onlyTheStaffSetsIt() {
        alice.performCommand("setspawn");
        assertFalse(Files.exists(file()));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "x: 1",
        "{world: w, x: 1, y: 2, z: 3, yaw: 0}",
        "{world: w, x: .nan, y: 2, z: 3, yaw: 0, pitch: 0}",
        "{world: w, x: a, y: 2, z: 3, yaw: 0, pitch: 0}",
        "{"
    })
    void refusesAFileItDoesNotUnderstand(String text) throws IOException {
        Path file = Files.writeString(folder.resolve("spawn.yml"), text);
        assertThrows(IllegalArgumentException.class, () -> new SpawnFile(file));
    }

    private Location setSpawn() {
        Location place = new Location(world, 10.5, 64, -3.25, 90, 12.5F);
        alice.setLocation(place);
        alice.setOp(true);
        alice.performCommand("setspawn");
        assertEquals("The spawn is now here.", message());

        return place;
    }

    private Location join(boolean isNew, Location place) {
        AsyncPlayerSpawnLocationEvent event = new AsyncPlayerSpawnLocationEvent(null, place, isNew);
        // Paper doesn't call it on the main thread.
        CompletableFuture.runAsync(() -> server.getPluginManager().callEvent(event)).join();

        return event.getSpawnLocation();
    }

    private Location respawn(boolean bed, Location place) {
        PlayerRespawnEvent event = new PlayerRespawnEvent(alice, place, bed, false, false, RespawnReason.DEATH);
        server.getPluginManager().callEvent(event);

        return event.getRespawnLocation();
    }

    private Path file() {
        return plugin.getDataFolder().toPath().resolve("spawn.yml");
    }

    private String message() {
        return PlainTextComponentSerializer.plainText().serialize(alice.nextComponentMessage());
    }
}
