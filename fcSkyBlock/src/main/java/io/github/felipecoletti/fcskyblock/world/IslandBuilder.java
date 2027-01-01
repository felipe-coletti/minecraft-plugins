package io.github.felipecoletti.fcskyblock.world;

import io.github.felipecoletti.fcskyblock.domain.Blueprint;
import io.github.felipecoletti.fcskyblock.domain.Blueprint.Spot;
import io.github.felipecoletti.fcskyblock.domain.Cell;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.structure.Structure;
import org.bukkit.structure.StructureManager;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CompletableFuture;

/** Builds new islands, each a copy of the same map, in the format of the structure blocks of the game. */
public final class IslandBuilder {
    private static final int FIRST_PALETTE = 0;
    private static final float WHOLE = 1;

    private final Structure map;
    private final Blueprint blueprint;
    private final List<ItemStack> items;

    private IslandBuilder(Structure map, Blueprint blueprint, List<ItemStack> items) {
        this.map = map;
        this.blueprint = blueprint;
        this.items = List.copyOf(items);
    }

    /** Throws {@link IllegalArgumentException}, saying what is wrong, when the file isn't a map of an island. */
    public static IslandBuilder read(StructureManager structures, Path file, List<ItemStack> items) {
        Structure map;

        try {
            map = structures.loadStructure(file.toFile());
        } catch (IOException | RuntimeException exception) {
            throw new IllegalArgumentException("it can't be read: " + exception.getMessage(), exception);
        }

        Spot size = new Spot(map.getSize().getBlockX(), map.getSize().getBlockY(), map.getSize().getBlockZ());

        return new IslandBuilder(map, Blueprint.of(size, find(map, Material.BEDROCK), find(map, Material.CHEST)),
                items);
    }

    /** Builds in the main thread, once the chunks are loaded: waiting for them there would freeze the server. */
    public CompletableFuture<Void> build(World world, Cell cell) {
        int chunkX = cell.centerX() >> 4;
        int chunkZ = cell.centerZ() >> 4;

        // Also the chunks around, which the game looks at when it places blocks on the border.
        return CompletableFuture.runAsync(() -> place(world, cell), building ->
                world.getChunksAtAsync(chunkX - 1, chunkZ - 1, chunkX + 1, chunkZ + 1, false, building));
    }

    private void place(World world, Cell cell) {
        Spot bedrock = blueprint.bedrock();
        Location corner = new Location(world, cell.centerX() - bedrock.x(),
                Blueprint.BEDROCK_HEIGHT - bedrock.y(), cell.centerZ() - bedrock.z());
        map.place(corner, true, StructureRotation.NONE, Mirror.NONE, FIRST_PALETTE, WHOLE, new Random());

        Spot chest = blueprint.chest();
        Inventory inventory = ((Chest) corner.add(chest.x(), chest.y(), chest.z()).getBlock().getState(false))
                .getBlockInventory();
        // Only what the configuration says, even if the map was saved with something in the chest.
        inventory.clear();
        inventory.addItem(items.stream().map(ItemStack::clone).toArray(ItemStack[]::new));
    }

    private static List<Spot> find(Structure map, Material material) {
        return map.getPalettes().stream()
                .limit(1)
                .flatMap(palette -> palette.getBlocks().stream())
                .filter(block -> block.getType() == material)
                .map(IslandBuilder::spot)
                .toList();
    }

    private static Spot spot(BlockState block) {
        return new Spot(block.getX(), block.getY(), block.getZ());
    }
}
