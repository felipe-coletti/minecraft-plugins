package io.github.felipecoletti.fcminesclassic;

import io.github.felipecoletti.fcminesclassic.domain.ClassicMine;
import io.github.felipecoletti.fcminesclassic.domain.Mixture;
import io.github.felipecoletti.libraries.mines.MineEntry;
import io.github.felipecoletti.libraries.mines.MineFile;
import io.github.felipecoletti.libraries.mines.Mines;
import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.yaml.StrictYaml;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** Reads {@code mines.yml}. */
final class MinesFile {
    private static final Set<String> OPTIONS = Set.of("blocks", "minutes", "refill-below");
    // A side this long is already 16 chunks, all kept loaded while the mine is filled.
    private static final int MAX_SIDE = 256;
    private static final long MAX_VOLUME = 1_000_000;
    private static final int MAX_MINUTES = 24 * 60;
    private static final int MAX_PARTS = 1_000_000;

    private MinesFile() {
    }

    /** Throws an {@link IllegalArgumentException} that says what is wrong with the text. */
    static Mines<ClassicMine> parse(String text) {
        Mines<ClassicMine> mines = MineFile.parse(text, OPTIONS, MinesFile::mine);

        for (ClassicMine mine : mines.all()) {
            for (ClassicMine other : mines.all()) {
                // The blocks would come back around who just arrived.
                if (mine.arrivesIn(other.area())) {
                    throw new IllegalArgumentException("players arrive at " + mine.name() + " inside " + other.name());
                }
            }
        }

        return mines;
    }

    private static ClassicMine mine(MineEntry entry) {
        Area area = entry.area();

        if (area.width() > MAX_SIDE || area.depth() > MAX_SIDE || area.volume() > MAX_VOLUME) {
            throw new IllegalArgumentException(entry.name() + " is too big: up to " + MAX_SIDE
                    + " blocks to each side and " + MAX_VOLUME + " in all");
        }

        return new ClassicMine(entry.name(), area, entry.arrival(), entry.monsters(), mixture(entry),
                Duration.ofMinutes(entry.whole("minutes", 1, MAX_MINUTES)),
                entry.has("refill-below") ? entry.whole("refill-below", 1, 99) : 0);
    }

    private static Mixture mixture(MineEntry entry) {
        Map<String, Integer> parts = new LinkedHashMap<>();
        StrictYaml.map(entry.options().get("blocks"), entry.name() + ", blocks").forEach((key, value) -> {
            if (parts.put(entry.block(key), entry.whole(value, String.valueOf(key), 1, MAX_PARTS)) != null) {
                throw new IllegalArgumentException(entry.name() + ": " + key + " is there twice");
            }
        });

        if (parts.isEmpty()) {
            throw new IllegalArgumentException(entry.name() + " needs blocks");
        }

        return new Mixture(parts);
    }
}
