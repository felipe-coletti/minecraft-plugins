package io.github.felipecoletti.fcmines;

import io.github.felipecoletti.fcmines.domain.Area;
import io.github.felipecoletti.fcmines.domain.ClassicMine;
import io.github.felipecoletti.fcmines.domain.NaturalMine;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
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
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The file and what players meet, on a simulated server that doesn't fill mines. */
class MinesPluginTest {
    private static final String CLASSIC = "mode: classic, world: w, from: [9, 9, 9], to: [0, 0, 0], arrival: [5, 10, 5, 90, 0], "
            + "blocks: {stone: 3, coal_ore: 1}, minutes: 10";

    private static final String NATURAL = "mode: natural, world: w, from: [0, 0, 0], to: [9, 9, 9], arrival: [5, 5, 5, 0, 0], "
            + "ores: [coal_ore, iron_ore], seconds: 60";

    private ServerMock server;
    private WorldMock world;
    private MinesPlugin plugin;
    private PlayerMock alice;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("w");
        world.loadChunk(0, 0);
        plugin = MockBukkit.load(MinesPlugin.class);
        alice = server.addPlayer("Alice");
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void readsAMine() {
        ClassicMine mine = MinesFile.parse("a: {" + CLASSIC + "}").classic().getFirst();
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
        assertTrue(CLASSIC.contains(right));
        String text = "a: {" + CLASSIC.replace(right, wrong) + "}";
        String message = assertThrows(IllegalArgumentException.class, () -> MinesFile.parse(text)).getMessage();
        assertTrue(message.contains(reason), message);
    }

    @Test
    void readsANaturalMine() {
        NaturalMine mine = (NaturalMine) MinesFile.parse("a: {" + NATURAL + "}").all().getFirst();
        assertEquals(Set.of("coal_ore", "iron_ore"), mine.ores());
        assertEquals("stone", mine.meanwhile());
        assertEquals(Duration.ofSeconds(60), mine.after());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "seconds: 60|minutes: 1|a has \"minutes\", which is none of",
        "seconds: 60|seconds: 0|is not a whole number",
        "seconds: 60|seconds: 60, meanwhile: iron_ore|iron_ore can't be an ore and what is in its place",
        "seconds: 60|seconds: 60, meanwhile: air|there is no solid block air",
        "seconds: 60|seconds: 60, blocks: {stone: 1}|which is none of",
        "mode: natural|mode: classic|which is none of",
        "mode: natural|mode: other|a needs a mode",
        "'[coal_ore, iron_ore]'|[]|needs ores",
        "'[coal_ore, iron_ore]'|[coal]|there is no solid block coal"
    })
    void refusesAWrongNaturalMine(String right, String wrong, String reason) {
        assertTrue(NATURAL.contains(right));
        String text = "a: {" + NATURAL.replace(right, wrong) + "}";
        String message = assertThrows(IllegalArgumentException.class, () -> MinesFile.parse(text)).getMessage();
        assertTrue(message.contains(reason), message);
    }

    @Test
    void onlyTheOresOfANaturalMineAreBrokenAndComeBack() throws IOException {
        reload("a: {" + NATURAL + "}");
        world.getBlockAt(1, 1, 1).setType(Material.IRON_ORE);
        world.getBlockAt(2, 1, 1).setType(Material.STONE);
        assertTrue(breakBlock(1, 1, 1));
        assertEquals("You can't use this mine yet.", message(alice));
        alice.addAttachment(plugin, "fcmines.mine.a", true);
        assertTrue(breakBlock(2, 1, 1));
        assertEquals("Only the ores of this mine can be broken.", message(alice));

        mine(1, 1, 1);
        assertEquals(Material.STONE, world.getBlockAt(1, 1, 1).getType());
        assertTrue(breakBlock(1, 1, 1));
        server.getScheduler().performTicks(40);
        assertEquals(Material.STONE, world.getBlockAt(1, 1, 1).getType());
        assertEquals("The ores of a are coming back.", run("mine refill a"));
        server.getScheduler().performTicks(20);
        assertEquals(Material.IRON_ORE, world.getBlockAt(1, 1, 1).getType());
    }

    @Test
    void theStaffChangesANaturalMineInCreativeMode() throws IOException {
        reload("a: {" + NATURAL + "}");
        world.getBlockAt(1, 1, 1).setType(Material.IRON_ORE);
        world.getBlockAt(2, 1, 1).setType(Material.IRON_ORE);
        alice.setOp(true);
        mine(1, 1, 1);
        mine(2, 1, 1);
        alice.setGameMode(GameMode.CREATIVE);
        assertFalse(breakBlock(1, 1, 1));
        world.getBlockAt(1, 1, 1).setType(Material.AIR);
        world.getBlockAt(2, 1, 1).setType(Material.GOLD_BLOCK);
        run("mine refill a");
        server.getScheduler().performTicks(20);
        assertEquals(Material.AIR, world.getBlockAt(1, 1, 1).getType());
        assertEquals(Material.GOLD_BLOCK, world.getBlockAt(2, 1, 1).getType());
    }

    @Test
    void refusesANameThatIsAnAction() {
        assertThrows(IllegalArgumentException.class, () -> MinesFile.parse("refill: {" + CLASSIC + "}"));
    }

    @Test
    void onlyWhoMayUseAMineBreaksItsBlocks() throws IOException {
        reload("a: {" + CLASSIC + "}");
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
        reload("a: {" + CLASSIC + "}");
        alice.addAttachment(plugin, "fcmines.mine.a", true);
        assertTrue(placeBlock(5, 5, 5));
        assertEquals("You can't build in a mine.", message(alice));
        assertFalse(placeBlock(5, 10, 5));
        alice.setOp(true);
        assertFalse(placeBlock(5, 5, 5));
    }

    @Test
    void asksBeforeErasingAnything() throws IOException {
        reload("a: {" + CLASSIC + "}");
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
        reload("a: {" + CLASSIC + "}");
        assertEquals("Nothing changed. In mines.yml, a needs a mode, classic or natural", reload("a: {x: 1}"));
        assertTrue(breakBlock(0, 0, 0));
    }

    @Test
    void theStaffsActionsAreNotForPlayers() {
        alice.performCommand("mine reload");
        assertTrue(message(alice).startsWith("/mine"));
        alice.performCommand("mine b");
        assertEquals("There is no mine b.", message(alice));
    }

    /** Breaks a block as the server does: first everyone is told, then it is gone. */
    private void mine(int x, int y, int z) {
        assertFalse(breakBlock(x, y, z));
        world.getBlockAt(x, y, z).setType(Material.AIR);
        server.getScheduler().performOneTick();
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
