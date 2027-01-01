package io.github.felipecoletti.libraries.mines;

import io.github.felipecoletti.libraries.places.Area;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/**
 * Gives each mine its monsters while someone is in it: each run brings at most one to a mine. The game itself only
 * brings monsters far from every player, which in most mines is nowhere, so here it brings none.
 *
 * <p>They hurt players and never the blocks, not even out of the mine.
 */
public final class MonsterSpawner<M extends Mine> implements Listener, Runnable {
    /** What someone asked for, and not the game. */
    private static final Set<SpawnReason> ASKED = Set.of(SpawnReason.CUSTOM, SpawnReason.COMMAND,
            SpawnReason.SPAWNER_EGG, SpawnReason.SPAWNER, SpawnReason.TRIAL_SPAWNER, SpawnReason.SLIME_SPLIT);

    private static final int TRIES = 20;
    private static final int NEAREST = 8;
    private static final int FARTHEST = 24;

    private final Server server;
    private final Supplier<Mines<M>> mines;
    private final RandomGenerator random;
    private final Map<Entity, String> born = new HashMap<>();

    public MonsterSpawner(Server server, Supplier<Mines<M>> mines, RandomGenerator random) {
        this.server = server;
        this.mines = mines;
        this.random = random;
    }

    @Override
    public void run() {
        born.entrySet().removeIf(entry -> isGone(entry.getKey(), entry.getValue()));

        for (M mine : mines.get().all()) {
            World world = server.getWorld(mine.area().world());

            if (world != null && born.values().stream().filter(mine.name()::equals).count() < mine.monsters().limit()) {
                bring(mine, world);
            }
        }
    }

    /** Takes every monster away. */
    public void clear() {
        born.keySet().forEach(Entity::remove);
        born.clear();
    }

    /** One that left its mine, or whose mine no longer has monsters, is taken away. */
    private boolean isGone(Entity monster, String name) {
        boolean stays = monster.isValid() && at(monster.getLocation())
                .filter(mine -> mine.name().equals(name) && mine.monsters().limit() > 0).isPresent();

        if (!stays) {
            monster.remove();
        }

        return !stays;
    }

    private void bring(M mine, World world) {
        List<Player> players = world.getPlayers().stream().filter(MonsterSpawner::isPlaying).toList();
        List<Player> inside = players.stream()
                .filter(player -> at(player.getLocation()).filter(mine::equals).isPresent()).toList();

        if (inside.isEmpty()) {
            return;
        }

        Location center = inside.get(random.nextInt(inside.size())).getLocation();

        for (int attempt = 0; attempt < TRIES; attempt++) {
            Optional<Location> place = place(mine, center)
                    .filter(found -> players.stream().noneMatch(player ->
                            player.getLocation().distanceSquared(found) < NEAREST * NEAREST));

            if (place.isPresent()) {
                String kind = mine.monsters().kinds().get(random.nextInt(mine.monsters().kinds().size()));
                Entity monster = world.spawnEntity(place.get(), EntityType.valueOf(kind.toUpperCase(Locale.ROOT)));
                // Not written with the world, or the ones from before a restart would add to the new ones.
                monster.setPersistent(false);
                born.put(monster, mine.name());
                return;
            }
        }
    }

    private static boolean isPlaying(Player player) {
        return !player.isDead()
                && (player.getGameMode() == GameMode.SURVIVAL || player.getGameMode() == GameMode.ADVENTURE);
    }

    /** A random place to stand around a player, in the mine: two free blocks over a solid one. */
    private Optional<Location> place(M mine, Location center) {
        Area area = mine.area();
        int x = near(center.getBlockX(), area.minX(), area.maxX());
        int y = near(center.getBlockY(), area.minY(), area.maxY());
        int z = near(center.getBlockZ(), area.minZ(), area.maxZ());
        World world = center.getWorld();

        // Down to the ground, because most free places of a cave are in the air.
        for (; isIn(mine, x, y, z) && world.isChunkLoaded(x >> 4, z >> 4); y--) {
            Block feet = world.getBlockAt(x, y, z);

            if (!isFree(feet)) {
                return Optional.empty();
            }

            if (feet.getRelative(BlockFace.DOWN).isSolid()) {
                return isIn(mine, x, y + 1, z) && isFree(feet.getRelative(BlockFace.UP))
                        ? Optional.of(new Location(world, x + 0.5, y, z + 0.5))
                        : Optional.empty();
            }
        }

        return Optional.empty();
    }

    /** A random coordinate near the one of a player, between the limits of the mine, where the player is. */
    private int near(int center, int min, int max) {
        return random.nextInt(Math.max(min, center - FARTHEST), Math.min(max, center + FARTHEST) + 1);
    }

    private static boolean isIn(Mine mine, int x, int y, int z) {
        return mine.area().contains(mine.area().world(), x, y, z);
    }

    private static boolean isFree(Block block) {
        return !block.isSolid() && !block.isLiquid();
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onSpawn(CreatureSpawnEvent event) {
        if (event.getEntity() instanceof Enemy && !ASKED.contains(event.getSpawnReason())
                && at(event.getLocation()).isPresent()) {
            event.setCancelled(true);
        }
    }

    // In the mine, no block breaks anyway. These are for a monster that has just left it.
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onExplosion(EntityExplodeEvent event) {
        if (born.containsKey(event.getEntity())) {
            event.blockList().clear();
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onChange(EntityChangeBlockEvent event) {
        if (born.containsKey(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    private Optional<M> at(Location place) {
        return mines.get().at(place.getWorld().getName(), place.getBlockX(), place.getBlockY(), place.getBlockZ());
    }
}
