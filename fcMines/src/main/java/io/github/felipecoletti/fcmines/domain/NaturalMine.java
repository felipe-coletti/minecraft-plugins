package io.github.felipecoletti.fcmines.domain;

import io.github.felipecoletti.libraries.mines.Area;
import io.github.felipecoletti.libraries.mines.Arrival;
import io.github.felipecoletti.libraries.mines.Mine;

import java.time.Duration;
import java.util.Set;

/**
 * A mine that someone built, where only the ores can be broken and each comes back by itself.
 *
 * @param ores the blocks that count as ores
 * @param meanwhile the block in the place of an ore until it comes back
 * @param after how long an ore takes to come back
 */
public record NaturalMine(String name, Area area, Arrival arrival, Set<String> ores, String meanwhile, Duration after)
        implements Mine {
    public NaturalMine {
        ores = Set.copyOf(ores);

        if (ores.contains(meanwhile)) {
            throw new IllegalArgumentException(name + ": " + meanwhile + " can't be an ore and what is in its place");
        }
    }
}
