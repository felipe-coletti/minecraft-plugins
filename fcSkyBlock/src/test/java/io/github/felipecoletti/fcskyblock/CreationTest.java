package io.github.felipecoletti.fcskyblock;

import io.github.felipecoletti.fcskyblock.domain.Growth;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import io.github.felipecoletti.fcskyblock.domain.Rules;
import io.github.felipecoletti.fcskyblock.storage.SqliteIslandStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CreationTest {
    private static final UUID ALICE = new UUID(0, 1);
    private static final Rules RULES =
            new Rules(new Growth(1, 3, BigDecimal.ONE, BigDecimal.ONE), 2, Duration.ofHours(24));

    @TempDir
    private Path folder;
    private final CompletableFuture<Void> building = new CompletableFuture<>();
    private SqliteIslandStore store;
    private Islands islands;
    private Creation creation;

    @BeforeEach
    void start() {
        store = new SqliteIslandStore(folder.resolve("islands.db"));
        islands = new Islands(store, RULES, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
        creation = new Creation(islands, cell -> building);
        islands.create(ALICE);
        creation.build(islands.of(ALICE).orElseThrow());
    }

    @AfterEach
    void close() {
        store.close();
    }

    @Test
    void aBuiltIslandStaysWhenTheServerStops() {
        building.complete(null);
        creation.undoUnfinished();
        assertTrue(islands.of(ALICE).isPresent());
    }

    @Test
    void anIslandThatFailedIsTakenBackWithoutAWait() {
        building.completeExceptionally(new IllegalStateException());
        assertFalse(islands.of(ALICE).isPresent());
        assertEquals(Duration.ZERO, islands.cooldown(ALICE));
    }

    @Test
    void anUnfinishedIslandIsTakenBackWhenTheServerStops() {
        creation.undoUnfinished();
        assertFalse(islands.of(ALICE).isPresent());
        assertEquals(Duration.ZERO, islands.cooldown(ALICE));
    }

    @Test
    void anIslandAbandonedMeanwhileStaysAbandoned() {
        islands.leave(ALICE);
        building.completeExceptionally(new IllegalStateException());
        assertFalse(islands.of(ALICE).isPresent());
        assertEquals(Duration.ofHours(24), islands.cooldown(ALICE));
    }
}
