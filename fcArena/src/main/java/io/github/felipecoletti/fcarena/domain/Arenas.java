package io.github.felipecoletti.fcarena.domain;

import java.util.List;
import java.util.Optional;

/** Every arena. No two overlap. */
public record Arenas(List<Arena> all) {
    public Arenas {
        all = List.copyOf(all);

        for (Arena arena : all) {
            for (Arena other : all) {
                if (arena != other && arena.area().overlaps(other.area())) {
                    throw new IllegalArgumentException(arena.name() + " and " + other.name() + " overlap");
                }
            }
        }
    }

    public Optional<Arena> find(String name) {
        return all.stream().filter(arena -> arena.name().equalsIgnoreCase(name)).findFirst();
    }

    public Optional<Arena> at(String world, int x, int y, int z) {
        return all.stream().filter(arena -> arena.area().contains(world, x, y, z)).findFirst();
    }
}
