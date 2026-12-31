package io.github.felipecoletti.fcmines;

import io.github.felipecoletti.fcmines.domain.Area;
import io.github.felipecoletti.fcmines.domain.Mine;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.MessageTarget;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.IOException;
import java.nio.file.Files;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The file and what players meet, on a simulated server that doesn't fill mines. */
class MinesPluginTest {
    private static final String MINE = "world: w, from: [9, 9, 9], to: [0, 0, 0], arrival: [5, 10, 5, 90, 0], "
            + "blocks: {stone: 3, coal_ore: 1}, minutes: 10";

    private ServerMock server;
    private WorldMock world;
    private MinesPlugin plugin;
    private PlayerMock alice;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("w");
        plugin = MockBukkit.load(MinesPlugin.class);
        alice = server.addPlayer("Alice");
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void readsAMine() {
        Mine mine = MinesFile.parse("a: {" + MINE + "}").all().getFirst();
        assertEquals(new Area("w", 0, 0, 0, 9, 9, 9), mine.area());
        assertEquals(Duration.ofMinutes(10), mine.every());
        assertEquals(0, mine.refillBelow());
        assertEquals(List.of("stone", "coal_ore"), List.copyOf(mine.mixture().parts().keySet()));
        assertEquals(List.of(), MinesFile.parse("# only comments").all());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "minutes: 10|minutes: 0|minutes: \"0\" is not a whole number from 1 to 1440",
        "minutes: 10|minutes: 1.5|is not a whole number",
        "minutes: 10|minute: 10|which is none of",
        ", minutes: 10|''|minutes: \"null\" is not",
        "minutes: 10|minutes: 10, refill-below: 100|refill-below: \"100\"",
        "world: w, |''|needs the name of its world",
        "from: [9, 9, 9]|from: [9, 9]|from needs 3 numbers",
        "from: [9, 9, 9]|from: [9.5, 9, 9]|from needs whole numbers",
        "from: [9, 9, 9]|from: [.nan, 9, 9]|from needs 3 numbers",
        "from: [9, 9, 9]|from: [900, 9, 9]|is too big",
        "from: [9, 9, 9]|from: [199, 99, 199]|is too big",
        "arrival: [5, 10, 5, 90, 0]|arrival: [5, 9, 5, 90, 0]|players arrive at a inside a",
        "stone: 3|stnoe: 3|there is no solid block stnoe",
        "stone: 3|water: 3|there is no solid block water",
        "stone: 3|stick: 3|there is no solid block stick",
        "stone: 3|stone: 0|is not a whole number",
        "'{stone: 3, coal_ore: 1}'|{}|needs blocks"
    })
    void refusesWhatItDoesNotUnderstandAndSaysWhy(String right, String wrong, String reason) {
        assertTrue(MINE.contains(right));
        String text = "a: {" + MINE.replace(right, wrong) + "}";
        String message = assertThrows(IllegalArgumentException.class, () -> MinesFile.parse(text)).getMessage();
        assertTrue(message.contains(reason), message);
    }

    @Test
    void refusesANameThatIsAnAction() {
        assertThrows(IllegalArgumentException.class, () -> MinesFile.parse("refill: {" + MINE + "}"));
    }

    @Test
    void onlyWhoMayUseAMineBreaksItsBlocks() throws IOException {
        reload("a: {" + MINE + "}");
        assertTrue(breakBlock(0, 0, 0));
        assertEquals("You can't use this mine yet.", message(alice));
        assertFalse(breakBlock(10, 0, 0));
        alice.addAttachment(plugin, "fcmines.mine.a", true);
        assertFalse(breakBlock(0, 0, 0));
        alice.performCommand("mine");
        assertEquals("Mines", message(alice));
        assertEquals("- a: 100% left, full again in 0:00", message(alice));
    }

    @Test
    void onlyTheStaffBuildsInAMine() throws IOException {
        reload("a: {" + MINE + "}");
        alice.addAttachment(plugin, "fcmines.mine.a", true);
        assertTrue(placeBlock(5, 5, 5));
        assertEquals("You can't build in a mine.", message(alice));
        assertFalse(placeBlock(5, 10, 5));
        alice.setOp(true);
        assertFalse(placeBlock(5, 5, 5));
    }

    @Test
    void asksBeforeErasingAnything() throws IOException {
        reload("a: {" + MINE + "}");
        world.getBlockAt(5, 5, 5).setType(Material.GOLD_BLOCK);
        server.getScheduler().performTicks(100);
        String answer = run("mine refill a");
        assertTrue(answer.startsWith("This erases everything from 0 0 0 to 9 9 9 in the world w"), answer);
        assertTrue(answer.endsWith("/mine refill a confirm."), answer);
        server.getScheduler().performTicks(100);
        assertEquals(Material.GOLD_BLOCK, world.getBlockAt(5, 5, 5).getType());
    }

    @Test
    void aWrongFileKeepsTheMines() throws IOException {
        reload("a: {" + MINE + "}");
        assertEquals("Nothing changed. In mines.yml, a has \"x\", which is none of arrival, blocks, from, minutes, "
                + "refill-below, to, world", reload("a: {x: 1}"));
        assertTrue(breakBlock(0, 0, 0));
    }

    @Test
    void theStaffsActionsAreNotForPlayers() {
        alice.performCommand("mine reload");
        assertTrue(message(alice).startsWith("/mine"));
        alice.performCommand("mine b");
        assertEquals("There is no mine b.", message(alice));
    }

    /** Answers whether it was refused. */
    private boolean breakBlock(int x, int y, int z) {
        Block block = world.getBlockAt(x, y, z);
        BlockBreakEvent event = new BlockBreakEvent(block, alice);
        server.getPluginManager().callEvent(event);

        return event.isCancelled();
    }

    private boolean placeBlock(int x, int y, int z) {
        Block block = world.getBlockAt(x, y, z);
        BlockPlaceEvent event = new BlockPlaceEvent(block, block.getState(), block, new ItemStack(Material.STONE),
                alice, true, EquipmentSlot.HAND);
        server.getPluginManager().callEvent(event);

        return event.isCancelled();
    }

    private String reload(String mines) throws IOException {
        Files.writeString(plugin.getDataFolder().toPath().resolve("mines.yml"), mines);

        return run("mine reload");
    }

    private String run(String command) {
        server.dispatchCommand(server.getConsoleSender(), command);

        return message(server.getConsoleSender());
    }

    private static String message(MessageTarget target) {
        return PlainTextComponentSerializer.plainText().serialize(target.nextComponentMessage());
    }
}
