package io.github.felipecoletti.fcmines.storage;

import io.github.felipecoletti.fcmines.domain.Place;
import io.github.felipecoletti.fcmines.domain.Rest;
import io.github.felipecoletti.fcmines.domain.RestingOres;
import io.github.felipecoletti.libraries.mines.Area;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RestingOresOnSqliteTest {
    private static final Place PLACE = new Place("world", 1, -2, 3);
    private static final Place FAR = new Place("world", 100, 0, 0);

    @TempDir
    private Path folder;

    @Test
    void anOreComesBackWhenItsTimeComesEvenAfterARestart() {
        try (SqliteRestStore store = store()) {
            RestingOres ores = at(0, store);
            ores.add(PLACE, "furnace[facing=east]", "stone", Duration.ofSeconds(60));
            ores.add(FAR, "coal_ore", "stone", Duration.ofSeconds(90));
        }

        try (SqliteRestStore store = store()) {
            assertEquals(List.of(), at(59, store).due());
            assertEquals(List.of(new Rest(PLACE, "furnace[facing=east]", "stone", Instant.ofEpochSecond(60))),
                    at(60, store).due());
            at(60, store).forget(PLACE);
        }

        try (SqliteRestStore store = store()) {
            assertEquals(List.of(FAR), at(1_000, store).due().stream().map(Rest::place).toList());
        }
    }

    @Test
    void hurriesOnlyAnArea() {
        try (SqliteRestStore store = store()) {
            RestingOres ores = at(0, store);
            ores.add(PLACE, "coal_ore", "stone", Duration.ofSeconds(60));
            ores.add(FAR, "coal_ore", "stone", Duration.ofSeconds(60));
            ores.hurry(new Area("world", 0, -5, 0, 5, 5, 5));
            assertEquals(List.of(PLACE), ores.due().stream().map(Rest::place).toList());
        }
    }

    private SqliteRestStore store() {
        return new SqliteRestStore(folder.resolve("ores.db"));
    }

    private static RestingOres at(long second, SqliteRestStore store) {
        return new RestingOres(store, Clock.fixed(Instant.ofEpochSecond(second), ZoneOffset.UTC));
    }
}
