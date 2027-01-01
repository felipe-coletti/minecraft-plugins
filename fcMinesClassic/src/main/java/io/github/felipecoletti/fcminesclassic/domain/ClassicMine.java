package io.github.felipecoletti.fcminesclassic.domain;

import io.github.felipecoletti.libraries.mines.Area;
import io.github.felipecoletti.libraries.mines.Arrival;
import io.github.felipecoletti.libraries.mines.Mine;

import java.time.Duration;

/**
 * A mine that is all blocks and is filled again all at once.
 *
 * @param every how long until it is filled again
 * @param refillBelow fills it sooner, when less than this percentage of its blocks is left. Zero for never
 */
public record ClassicMine(String name, Area area, Arrival arrival, Mixture mixture, Duration every, int refillBelow)
        implements Mine {
}
