package io.github.felipecoletti.fcwarp;

import io.github.felipecoletti.libraries.places.Place;
import io.github.felipecoletti.libraries.places.Places;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WarpPluginTest {
    @TempDir
    private Path folder;
    private ServerMock server;
    private WorldMock world;
    private WarpPlugin plugin;
    private PlayerMock alice;
    private PlayerMock staff;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        plugin = MockBukkit.load(WarpPlugin.class);
        alice = server.addPlayer("Alice");
        staff = server.addPlayer("Staff");
        staff.setOp(true);
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void theStaffCreatesMovesAndDeletesWarps() throws IOException {
        assertEquals("There are no warps for you yet.", run(alice, "warp"));
        assertEquals("The warp market is now here.", setAt(1, "Market"));
        assertEquals("The warp market is now here.", setAt(5, "market"));
        // Names that YAML would read as something else.
        setAt(6, "yes");
        setAt(7, "1e3");
        assertEquals(List.of("1e3", "market", "yes"), saved().names());
        assertEquals(Optional.of(new Place("world", 5, 64, 0, 0, 0)), saved().find("market"));

        assertEquals("The warp market was deleted.", run(staff, "delwarp market"));
        assertEquals("There is no warp market.", run(staff, "delwarp market"));
        assertEquals(List.of("1e3", "yes"), saved().names());
        assertEquals("There is no warp market.", run(alice, "warp market"));
    }

    @Test
    void refusesANameThatIsHardToWrite() throws IOException {
        assertEquals("The name of a warp has only a to z, 0 to 9, _ and -.", setAt(1, "a.b"));
        assertEquals(List.of(), saved().names());
    }

    @Test
    void onlyTheStaffChangesWarps() throws IOException {
        setAt(1, "market");
        alice.performCommand("setwarp other");
        alice.performCommand("delwarp market");
        assertEquals(List.of("market"), saved().names());
    }

    @Test
    void aWarpIsForEveryoneUntilItIsDenied() {
        setAt(1, "market");
        setAt(2, "vip");
        assertEquals("Warps: market, vip", run(alice, "warp"));
        alice.addAttachment(plugin, "fcwarp.warp.vip", false);
        assertEquals("Warps: market", run(alice, "warp"));
        assertEquals("You can't go to vip yet.", run(alice, "warp vip"));
        assertEquals(List.of("market"), server.getCommandTabComplete(alice, "warp "));
    }

    @Test
    void aDeletedWarpTakesItsPermissionAway() {
        setAt(1, "market");
        run(staff, "delwarp market");
        assertNull(server.getPluginManager().getPermission("fcwarp.warp.market"));
    }

    @Test
    void saysSoWhenTheWorldIsGone() throws IOException {
        Warps warps = new Warps(folder.resolve("warps.yml"));
        warps.set("old", new Place("gone", 1, 2, 3, 0, 0));
        assertEquals(Optional.empty(), Places.locate(warps.find("old").orElseThrow(), server));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "a: 1", "a: {world: w}", "A: {world: w, x: 1, y: 2, z: 3, yaw: 0, pitch: 0}"})
    void refusesAFileItDoesNotUnderstand(String text) throws IOException {
        Path file = Files.writeString(folder.resolve("warps.yml"), text);
        assertThrows(IllegalArgumentException.class, () -> new Warps(file));
    }

    private String setAt(double x, String name) {
        staff.setLocation(new Location(world, x, 64, 0));

        return run(staff, "setwarp " + name);
    }

    private Warps saved() throws IOException {
        return new Warps(plugin.getDataFolder().toPath().resolve("warps.yml"));
    }

    private static String run(PlayerMock player, String command) {
        player.performCommand(command);

        return PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage());
    }
}
