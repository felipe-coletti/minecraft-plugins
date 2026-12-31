package io.github.felipecoletti.fcmines.domain;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefillsTest {
    private static final Mixture STONE = new Mixture(Map.of("stone", 1));
    private static final Arrival OUTSIDE = new Arrival(0, 100, 0, 0, 0);

    // 100 blocks.
    private final ClassicMine mine = mine("a", Area.between("world", new int[] {9, 0, 9}, new int[] {0, 0, 0}));
    private final Map<String, Area> approved = new HashMap<>();
    private Instant now = Instant.EPOCH;
    private Refills refills;

    @BeforeEach
    void start() {
        Approvals approvals = new Approvals() {
            @Override
            public boolean isApproved(String name, Area area) {
                return area.equals(approved.get(name));
            }

            @Override
            public void approve(String name, Area area) {
                approved.put(name, area);
            }
        };
        Clock clock = new Clock() {
            @Override
            public ZoneId getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return now;
            }
        };
        refills = new Refills(new Mines(List.of(mine)), approvals, clock);
    }

    @Test
    void neverFillsWithoutApproval() {
        assertEquals(List.of(), refills.due());
        assertEquals(List.of(mine), refills.waiting());
        refills.approve(mine);
        assertEquals(List.of(mine), refills.due());
        assertEquals(List.of(), refills.waiting());

        ClassicMine moved = mine("a", new Area("world", 0, 1, 0, 9, 1, 9));
        refills.replace(new Mines(List.of(moved)));
        assertEquals(List.of(), refills.due());
    }

    @Test
    void fillsWhenTheTimeComes() {
        fill();
        refills.blockBroken(mine);
        pass(Duration.ofMinutes(9).plusSeconds(59));
        assertEquals(List.of(), refills.due());
        assertEquals(Duration.ofSeconds(1), refills.timeLeft(mine));
        pass(Duration.ofSeconds(1));
        assertEquals(List.of(mine), refills.due());
        refills.started(mine);
        assertEquals(List.of(), refills.due());
    }

    @Test
    void theFirstBlockAfterALongRestDoesNotFillIt() {
        fill();
        pass(Duration.ofHours(5));
        assertEquals(List.of(), refills.due());
        refills.blockBroken(mine);
        assertEquals(List.of(), refills.due());
        assertEquals(Duration.ofMinutes(10), refills.timeLeft(mine));
    }

    @Test
    void fillsSoonerWhenLittleIsLeft() {
        fill();
        breakBlocks(70);
        assertEquals(30, refills.percentLeft(mine));
        assertEquals(List.of(), refills.due());
        breakBlocks(1);
        assertEquals(List.of(mine), refills.due());
        breakBlocks(200);
        assertEquals(0, refills.percentLeft(mine));
    }

    @Test
    void refusesMinesThatGetInTheWay() {
        Mine near = mine("b", new Area("world", 9, 0, 9, 12, 3, 12));
        assertThrows(IllegalArgumentException.class, () -> new Mines(List.of(mine, near)));
        Mine elsewhere = mine("b", new Area("other", 9, 0, 9, 12, 3, 12));
        assertEquals(elsewhere, new Mines(List.of(mine, elsewhere)).at("other", 9, 3, 12).orElseThrow());

        // The head of who arrives would be in the lowest layer.
        Mine buried = new ClassicMine("c", new Area("world", 50, 50, 50, 60, 60, 60), new Arrival(5.5, -1, 5.5, 0, 0), STONE,
                Duration.ofMinutes(10), 0);
        assertThrows(IllegalArgumentException.class, () -> new Mines(List.of(mine, buried)));
    }

    @Test
    void mixesInProportion() {
        Mixture mixture = new Mixture(Map.of("stone", 3, "coal_ore", 1));
        SplittableRandom random = new SplittableRandom(1);
        int coal = 0;

        for (int count = 0; count < 10_000; count++) {
            coal += mixture.pick(random).equals("coal_ore") ? 1 : 0;
        }

        assertTrue(coal > 2_300 && coal < 2_700, coal + " of coal");
    }

    private void fill() {
        refills.approve(mine);
        refills.started(mine);
        refills.finished(mine);
    }

    private void breakBlocks(int count) {
        for (int block = 0; block < count; block++) {
            refills.blockBroken(mine);
        }
    }

    private void pass(Duration time) {
        now = now.plus(time);
    }

    private static ClassicMine mine(String name, Area area) {
        return new ClassicMine(name, area, OUTSIDE, STONE, Duration.ofMinutes(10), 30);
    }
}
