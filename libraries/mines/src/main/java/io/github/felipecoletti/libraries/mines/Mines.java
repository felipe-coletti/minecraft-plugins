package io.github.felipecoletti.libraries.mines;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** The mines of a plugin, in the order they are shown. */
public record Mines<M extends Mine>(List<M> all) {
    public Mines {
        all = List.copyOf(all);

        for (M mine : all) {
            for (M other : all) {
                if (other != mine && other.area().overlaps(mine.area())) {
                    throw new IllegalArgumentException(mine.name() + " and " + other.name() + " overlap");
                }
            }
        }
    }

    public Optional<M> find(String name) {
        return all.stream().filter(mine -> mine.name().equals(name.toLowerCase(Locale.ROOT))).findFirst();
    }

    public Optional<M> at(String world, int x, int y, int z) {
        return all.stream().filter(mine -> mine.area().contains(world, x, y, z)).findFirst();
    }
}
