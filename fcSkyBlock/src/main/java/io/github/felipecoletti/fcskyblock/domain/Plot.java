package io.github.felipecoletti.fcskyblock.domain;

/** A chunk of an island, counted from the one in its middle. */
public record Plot(int x, int z) {
    /** Whether it is in the square with this side, in chunks, around the middle one. The side is odd. */
    boolean isWithin(int side) {
        return Math.abs(x) <= side / 2 && Math.abs(z) <= side / 2;
    }

    /** The one next to it, a step away in each direction. */
    Plot next(int stepX, int stepZ) {
        return new Plot(x + stepX, z + stepZ);
    }
}
