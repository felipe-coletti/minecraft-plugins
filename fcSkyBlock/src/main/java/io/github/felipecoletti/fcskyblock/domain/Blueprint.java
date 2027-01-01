package io.github.felipecoletti.fcskyblock.domain;

import java.util.List;

/**
 * The measures of the map that new islands are copied from, counted from its lowest corner.
 *
 * @param bedrock what goes in the middle of the chunk. It can't be broken, so there is always a place to come back to
 * @param chest where the first items of the player go
 */
public record Blueprint(Spot size, Spot bedrock, Spot chest) {
    /** The height of the bedrock in the world. */
    public static final int BEDROCK_HEIGHT = 62;

    private static final int LOWEST = -64;
    private static final int HIGHEST = 319;
    private static final int CHUNK = 16;

    // The center of a cell is this far from the first block of its chunk.
    private static final int MIDDLE = 8;

    public Blueprint {
        if (isOut(size.x(), bedrock.x()) || isOut(size.z(), bedrock.z())) {
            throw new IllegalArgumentException("the map doesn't fit in a chunk with its bedrock in the middle: it can "
                    + "have up to " + MIDDLE + " blocks to the west and north of it and " + (CHUNK - MIDDLE - 1)
                    + " to the east and south");
        }

        if (BEDROCK_HEIGHT - bedrock.y() < LOWEST
                || BEDROCK_HEIGHT - bedrock.y() + size.y() - 1 > HIGHEST) {
            throw new IllegalArgumentException("the map is too high for the world");
        }
    }

    /** Throws {@link IllegalArgumentException}, saying what is wrong, when a map can't be an island. */
    public static Blueprint of(Spot size, List<Spot> bedrock, List<Spot> chests) {
        return new Blueprint(size, single(bedrock, "block of bedrock, under where players arrive"),
                single(chests, "chest, for the first items"));
    }

    private static Spot single(List<Spot> spots, String what) {
        if (spots.size() != 1) {
            throw new IllegalArgumentException("the map needs exactly one " + what + ", and has " + spots.size());
        }

        return spots.getFirst();
    }

    private static boolean isOut(int side, int middle) {
        return middle > MIDDLE || side - middle > CHUNK - MIDDLE;
    }

    public record Spot(int x, int y, int z) {
    }
}
