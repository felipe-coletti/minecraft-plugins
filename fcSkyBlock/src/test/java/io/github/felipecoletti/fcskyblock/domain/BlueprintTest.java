package io.github.felipecoletti.fcskyblock.domain;

import io.github.felipecoletti.fcskyblock.domain.Blueprint.Spot;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlueprintTest {
    private static final Spot CHEST = new Spot(0, 1, 0);

    @Test
    void aMapMayFillTheWholeChunk() {
        Spot middle = new Spot(8, 0, 8);
        assertEquals(middle, Blueprint.of(new Spot(16, 48, 16), List.of(middle), List.of(CHEST)).bedrock());
    }

    @Test
    void refusesAMapThatLeavesTheChunk() {
        assertRefused("doesn't fit", new Spot(16, 9, 16), new Spot(7, 0, 8));
        assertRefused("doesn't fit", new Spot(16, 9, 16), new Spot(8, 0, 9));
        assertRefused("doesn't fit", new Spot(3, 9, 17), new Spot(1, 0, 8));
    }

    @Test
    void refusesAMapThatLeavesTheWorld() {
        assertRefused("too high", new Spot(3, 259, 3), new Spot(1, 0, 1));
        assertRefused("too high", new Spot(3, 200, 3), new Spot(1, 127, 1));
    }

    @Test
    void refusesAMapWithoutWhatAnIslandNeeds() {
        Spot size = new Spot(3, 3, 3);
        Spot bedrock = new Spot(1, 0, 1);
        assertTrue(reason(() -> Blueprint.of(size, List.of(), List.of(CHEST))).contains("bedrock"));
        assertTrue(reason(() -> Blueprint.of(size, List.of(bedrock, CHEST), List.of(CHEST))).contains("has 2"));
        assertTrue(reason(() -> Blueprint.of(size, List.of(bedrock), List.of())).contains("chest"));
    }

    private static void assertRefused(String why, Spot size, Spot bedrock) {
        String reason = reason(() -> Blueprint.of(size, List.of(bedrock), List.of(CHEST)));
        assertTrue(reason.contains(why), reason);
    }

    private static String reason(Runnable creation) {
        return assertThrows(IllegalArgumentException.class, creation::run).getMessage();
    }
}
