package io.github.felipecoletti.fcskyblock.world;

import io.github.felipecoletti.fcskyblock.domain.Cell;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IslandBuilderTest {
    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void anIslandFitsInTheMiddleChunk() {
        MockBukkit.mock();
        World world = new WorldMock(Material.AIR, 0);
        Cell cell = new Cell(-1, 0);
        new IslandBuilder(world, List.of(new ItemStack(Material.LAVA_BUCKET))).build(cell);
        Map<Material, Integer> found = new EnumMap<>(Material.class);

        for (int x = -24; x < 24; x++) {
            for (int z = -24; z < 24; z++) {
                for (int y = 55; y < 80; y++) {
                    Block block = world.getBlockAt(cell.centerX() + x, y, cell.centerZ() + z);

                    if (!block.getType().isAir()) {
                        found.merge(block.getType(), 1, Integer::sum);
                        assertTrue(x >= -8 && x < 8 && z >= -8 && z < 8, block + " is out of the chunk");
                    }
                }
            }
        }

        // An L of three squares of nine blocks, three layers deep.
        assertEquals(27, found.get(Material.GRASS_BLOCK));
        assertEquals(53, found.get(Material.DIRT));
        assertEquals(1, found.get(Material.BEDROCK));
        assertEquals(4, found.get(Material.OAK_LOG));
        Block chest = world.getBlockAt(cell.centerX(), IslandBuilder.GROUND + 1, cell.centerZ() + 4);
        assertTrue(((Chest) chest.getState()).getBlockInventory().contains(Material.LAVA_BUCKET));
    }
}
