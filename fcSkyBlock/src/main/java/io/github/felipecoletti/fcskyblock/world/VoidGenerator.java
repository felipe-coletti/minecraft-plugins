package io.github.felipecoletti.fcskyblock.world;

import io.github.felipecoletti.fcskyblock.domain.Blueprint;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

/** Generates nothing: everything a {@link ChunkGenerator} doesn't ask for is left empty. */
public final class VoidGenerator extends ChunkGenerator {
    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo world) {
        return new BiomeProvider() {
            @Override
            public Biome getBiome(WorldInfo info, int x, int y, int z) {
                return Biome.PLAINS;
            }

            @Override
            public List<Biome> getBiomes(WorldInfo info) {
                return List.of(Biome.PLAINS);
            }
        };
    }

    /** Without it, the server would look for ground that doesn't exist. */
    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 0, Blueprint.BEDROCK_HEIGHT + 3, 0);
    }
}
