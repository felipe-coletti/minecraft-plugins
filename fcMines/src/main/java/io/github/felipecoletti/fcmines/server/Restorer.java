package io.github.felipecoletti.fcmines.server;

import io.github.felipecoletti.fcmines.domain.NaturalMine;
import io.github.felipecoletti.fcmines.domain.Place;
import io.github.felipecoletti.fcmines.domain.Rest;
import io.github.felipecoletti.fcmines.domain.RestingOres;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.plugin.Plugin;

/** Puts another block in the place of each ore that is mined and brings the ore back when its time comes. */
public final class Restorer {
    private final Plugin plugin;
    private final RestingOres resting;

    public Restorer(Plugin plugin, RestingOres resting) {
        this.plugin = plugin;
        this.resting = resting;
    }

    /** For an ore that is about to be broken. */
    public void mined(Block block, NaturalMine mine) {
        // First, for the ore to come back even if the server stops right after.
        resting.add(place(block), block.getBlockData().getAsString(), mine.meanwhile(), mine.after());
        Material meanwhile = Material.matchMaterial(mine.meanwhile());
        // The server only takes the ore away after telling everyone about it.
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (block.getType().isAir()) {
                block.setType(meanwhile, false);
            }
        });
    }

    /** For a place that the staff changed by hand. */
    public void changed(Block block) {
        resting.forget(place(block));
    }

    public void restoreDue() {
        resting.due().forEach(this::restore);
    }

    // Waits for the chunk to be loaded, which it always is by the time someone sees it.
    private void restore(Rest rest) {
        Place place = rest.place();
        World world = plugin.getServer().getWorld(place.world());

        if (world == null || !world.isChunkLoaded(place.x() >> 4, place.z() >> 4)) {
            return;
        }

        Block block = world.getBlockAt(place.x(), place.y(), place.z());

        // Anything else was put there since, by someone who wanted it there.
        if (block.getType().isAir() || block.getType() == Material.matchMaterial(rest.meanwhile())) {
            block.setBlockData(plugin.getServer().createBlockData(rest.ore()), false);
        }

        resting.forget(place);
    }

    private static Place place(Block block) {
        return new Place(block.getWorld().getName(), block.getX(), block.getY(), block.getZ());
    }
}
