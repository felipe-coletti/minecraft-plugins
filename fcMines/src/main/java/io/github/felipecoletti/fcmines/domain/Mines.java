package io.github.felipecoletti.fcmines.domain;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** The mines, in the order they are shown. */
public record Mines(List<Mine> all) {
    public Mines {
        all = List.copyOf(all);

        for (Mine mine : all) {
            for (Mine other : all) {
                if (other instanceof ClassicMine && buries(other.area(), mine)) {
                    throw new IllegalArgumentException("players arrive at " + mine.name() + " inside " + other.name());
                }

                if (other != mine && other.area().overlaps(mine.area())) {
                    throw new IllegalArgumentException(mine.name() + " and " + other.name() + " overlap");
                }
            }
        }
    }

    // Both the feet and the head.
    private static boolean buries(Area area, Mine mine) {
        Arrival arrival = mine.arrival();
        int x = (int) Math.floor(arrival.x());
        int y = (int) Math.floor(arrival.y());
        int z = (int) Math.floor(arrival.z());

        return area.contains(mine.area().world(), x, y, z) || area.contains(mine.area().world(), x, y + 1, z);
    }

    public List<ClassicMine> classic() {
        return all.stream().filter(ClassicMine.class::isInstance).map(ClassicMine.class::cast).toList();
    }

    public Optional<Mine> find(String name) {
        return all.stream().filter(mine -> mine.name().equals(name.toLowerCase(Locale.ROOT))).findFirst();
    }

    public Optional<Mine> at(String world, int x, int y, int z) {
        return all.stream().filter(mine -> mine.area().contains(world, x, y, z)).findFirst();
    }
}
