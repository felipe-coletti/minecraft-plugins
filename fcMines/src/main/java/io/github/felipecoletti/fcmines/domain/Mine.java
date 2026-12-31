package io.github.felipecoletti.fcmines.domain;

import java.time.Duration;

/**
 * A place that fills up with blocks again and again.
 *
 * @param every how long until it is filled again
 * @param refillBelow fills it sooner, when less than this percentage of its blocks is left. Zero for never
 */
public record Mine(String name, Area area, Arrival arrival, Mixture mixture, Duration every, int refillBelow) {
}
