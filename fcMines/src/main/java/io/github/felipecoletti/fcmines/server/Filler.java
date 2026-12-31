package io.github.felipecoletti.fcmines.server;

import io.github.felipecoletti.fcmines.domain.Area;
import io.github.felipecoletti.fcmines.domain.Arrival;
import io.github.felipecoletti.fcmines.domain.ClassicMine;
import io.github.felipecoletti.fcmines.domain.Mine;
import io.github.felipecoletti.fcmines.domain.Refills;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.random.RandomGenerator;

/** Fills mines with blocks, a little on each tick so the server doesn't stop, after taking the players out. */
public final class Filler {
    private static final int BLOCKS_PER_TICK = 2_500;

    private final Plugin plugin;
    private final Refills refills;
    private final RandomGenerator random;
    private final Consumer<Player> takenOut;
    // Counts the times all was cancelled: whatever was asked before no longer happens.
    private int generation;
    private final Set<Filling> fillings = new HashSet<>();

    /** {@code takenOut} is told of each player taken out of a mine. */
    public Filler(Plugin plugin, Refills refills, RandomGenerator random, Consumer<Player> takenOut) {
        this.plugin = plugin;
        this.refills = refills;
        this.random = random;
        this.takenOut = takenOut;
    }

    public void fillDue() {
        refills.due().forEach(this::fill);
    }

    /** Stops what is being filled. Those mines stay as they are. */
    public void cancelAll() {
        generation++;
        List.copyOf(fillings).forEach(Filling::stop);
    }

    /** Fills a mine that isn't being filled. Answers false, after saying why in the log, when it can't. */
    public boolean fill(ClassicMine mine) {
        refills.started(mine);
        Area area = mine.area();
        World world = plugin.getServer().getWorld(area.world());

        if (world == null || area.minY() < world.getMinHeight() || area.maxY() >= world.getMaxHeight()) {
            plugin.getLogger().warning("The mine " + mine.name() + " was not filled: "
                    + (world == null ? "there is no world " + area.world() : "it goes beyond the height of its world"));
            refills.finished(mine);
            return false;
        }

        int asked = generation;
        List<CompletableFuture<Chunk>> chunks = new ArrayList<>();
        Location arrival = location(mine, world);
        chunks.add(world.getChunkAtAsync(arrival));

        for (int x = area.minX() >> 4; x <= area.maxX() >> 4; x++) {
            for (int z = area.minZ() >> 4; z <= area.maxZ() >> 4; z++) {
                chunks.add(world.getChunkAtAsync(x, z));
            }
        }

        CompletableFuture.allOf(chunks.toArray(CompletableFuture[]::new)).thenRun(() -> {
            if (asked == generation && plugin.isEnabled()) {
                new Filling(mine, world, arrival, chunks.stream().map(CompletableFuture::join).toList()).start();
            }
        });

        return true;
    }

    public static Location location(Mine mine, World world) {
        Arrival arrival = mine.arrival();

        return new Location(world, arrival.x(), arrival.y(), arrival.z(), arrival.yaw(), arrival.pitch());
    }

    private final class Filling extends BukkitRunnable {
        private final ClassicMine mine;
        private final World world;
        private final Location arrival;
        private final List<Chunk> chunks;
        private final Map<String, BlockData> blocks = new HashMap<>();
        private long next;

        private Filling(ClassicMine mine, World world, Location arrival, List<Chunk> chunks) {
            this.mine = mine;
            this.world = world;
            this.arrival = arrival;
            this.chunks = chunks;
            mine.mixture().parts().keySet().forEach(name ->
                    blocks.put(name, Bukkit.createBlockData(Material.matchMaterial(name))));
        }

        private void start() {
            fillings.add(this);
            chunks.forEach(chunk -> chunk.addPluginChunkTicket(plugin));
            runTaskTimer(plugin, 0, 1);
        }

        private void stop() {
            cancel();
            chunks.forEach(chunk -> chunk.removePluginChunkTicket(plugin));
            fillings.remove(this);
        }

        @Override
        public void run() {
            takePlayersOut();
            Area area = mine.area();
            long end = Math.min(next + BLOCKS_PER_TICK, area.volume());

            // Layer by layer, from the bottom.
            for (; next < end; next++) {
                int inLayer = (int) (next % ((long) area.width() * area.depth()));
                int x = area.minX() + inLayer % area.width();
                int y = area.minY() + (int) (next / ((long) area.width() * area.depth()));
                int z = area.minZ() + inLayer / area.width();
                // Without telling the blocks around, which would make sand fall and cost much more.
                world.getBlockAt(x, y, z).setBlockData(blocks.get(mine.mixture().pick(random)), false);
            }

            if (next == area.volume()) {
                stop();
                refills.finished(mine);
            }
        }

        // On every tick, because someone may enter meanwhile.
        private void takePlayersOut() {
            for (Player player : List.copyOf(world.getPlayers())) {
                Location location = player.getLocation();
                Area area = mine.area();
                boolean inside = area.contains(world.getName(), location.getBlockX(), location.getBlockY(),
                        location.getBlockZ()) || area.contains(world.getName(), location.getBlockX(),
                        location.getBlockY() + 1, location.getBlockZ());

                if (inside && player.getGameMode() != GameMode.SPECTATOR) {
                    player.leaveVehicle();
                    player.teleport(arrival);
                    takenOut.accept(player);
                }
            }
        }
    }
}
