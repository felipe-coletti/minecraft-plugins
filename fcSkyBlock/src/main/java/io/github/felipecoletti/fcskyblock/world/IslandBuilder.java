package io.github.felipecoletti.fcskyblock.world;

import io.github.felipecoletti.fcskyblock.domain.Cell;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.block.data.type.Leaves;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Builds a new island, all within one chunk: ground in the shape of an L, with a tree at one end and a chest at the
 * other. Players arrive at its corner, which is the middle of the chunk.
 */
public final class IslandBuilder {
    /** The height of the grass. */
    public static final int GROUND = 64;

    /** How many blocks thick the ground is, grass included. */
    private static final int THICKNESS = 3;

    /** How far from the corner the end of each arm is. */
    private static final int ARM = 4;

    private static final int TRUNK = 4;

    private final World world;
    private final List<ItemStack> chest;

    public IslandBuilder(World world, List<ItemStack> chest) {
        this.world = world;
        this.chest = List.copyOf(chest);
    }

    public void build(Cell cell) {
        Block center = world.getBlockAt(cell.centerX(), GROUND, cell.centerZ());

        for (int depth = 0; depth < THICKNESS; depth++) {
            ground(center.getRelative(0, -depth, 0), depth == 0 ? Material.GRASS_BLOCK : Material.DIRT);
        }

        // Can't be broken, so there is always a place to come back to.
        center.getRelative(0, 1 - THICKNESS, 0).setType(Material.BEDROCK);
        tree(center.getRelative(ARM, 1, 0));

        Block chestBlock = center.getRelative(0, 1, ARM);
        chestBlock.setType(Material.CHEST);
        ((Chest) chestBlock.getState(false)).getBlockInventory().addItem(chest.stream()
                .map(ItemStack::clone)
                .toArray(ItemStack[]::new));
    }

    /** A layer of the L, whose arms are three blocks wide. */
    private static void ground(Block corner, Material material) {
        for (int along = -1; along <= ARM; along++) {
            for (int across = -1; across <= 1; across++) {
                corner.getRelative(along, 0, across).setType(material);
                corner.getRelative(across, 0, along).setType(material);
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
