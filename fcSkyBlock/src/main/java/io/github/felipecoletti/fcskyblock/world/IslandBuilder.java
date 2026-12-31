package io.github.felipecoletti.fcskyblock.world;

import io.github.felipecoletti.fcskyblock.domain.Cell;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/** Builds a new island: a round piece of ground with a tree and a chest, all within one chunk. */
public final class IslandBuilder {
    /** The height of the grass. */
    public static final int GROUND = 64;

    private static final int TREE_X = -2;
    private static final int CHEST_X = 2;
    private static final int TRUNK = 4;

    private final World world;
    private final List<ItemStack> chest;

    public IslandBuilder(World world, List<ItemStack> chest) {
        this.world = world;
        this.chest = List.copyOf(chest);
    }

    public void build(Cell cell) {
        Block center = world.getBlockAt(cell.centerX(), GROUND, cell.centerZ());
        disc(center, 10, Material.GRASS_BLOCK);
        disc(center.getRelative(0, -1, 0), 8, Material.DIRT);
        disc(center.getRelative(0, -2, 0), 4, Material.DIRT);
        disc(center.getRelative(0, -3, 0), 1, Material.DIRT);
        // Can't be broken, so there is always a place to come back to.
        center.getRelative(0, -3, 0).setType(Material.BEDROCK);
        tree(center.getRelative(TREE_X, 1, 0));

        Block chestBlock = center.getRelative(CHEST_X, 1, 0);
        chestBlock.setType(Material.CHEST);
        ((Chest) chestBlock.getState(false)).getBlockInventory().addItem(chest.stream()
                .map(ItemStack::clone)
                .toArray(ItemStack[]::new));
    }

    private static void disc(Block center, int radiusSquared, Material material) {
        int radius = (int) Math.sqrt(radiusSquared);

        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z <= radiusSquared) {
                    center.getRelative(x, 0, z).setType(material);
                }
            }
        }
    }

    private static void tree(Block root) {
        for (int y = 0; y < TRUNK; y++) {
            root.getRelative(0, y, 0).setType(Material.OAK_LOG);
        }

        for (int y = TRUNK - 2; y <= TRUNK; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    // How far the leaf is from the trunk. Leaves that don't know it fall.
                    int distance = Math.abs(x) + Math.abs(z) + Math.max(0, y - TRUNK + 1);
                    boolean corner = y == TRUNK && x != 0 && z != 0;

                    if (distance > 0 && !corner) {
                        Leaves leaves = (Leaves) Material.OAK_LEAVES.createBlockData();
                        leaves.setDistance(distance);
                        root.getRelative(x, y, z).setBlockData(leaves);
                    }
                }
            }
        }
    }
}
