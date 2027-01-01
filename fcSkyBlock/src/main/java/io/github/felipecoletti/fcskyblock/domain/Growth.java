package io.github.felipecoletti.fcskyblock.domain;

import java.math.BigDecimal;

/**
 * How large islands are and what growing costs.
 *
 * @param start the side of the square every island has from the start, in chunks
 * @param max the side of the square that bought chunks have to be in
 * @param price what the first chunk that an island buys costs
 * @param increase how much more each one costs than the one before
 */
public record Growth(int start, int max, BigDecimal price, BigDecimal increase) {
    /** Islands this large are still over 100 blocks apart. */
    private static final int LARGEST = 25;

    private static final int DECIMALS = 2;

    public Growth {
        requireSide(start, "chunks.start");
        requireSide(max, "chunks.max");

        if (max < start) {
            throw new IllegalArgumentException("chunks.max can't be less than chunks.start");
        }

        if (price.signum() <= 0 || price.stripTrailingZeros().scale() > DECIMALS) {
            throw new IllegalArgumentException("chunks.price must be above zero, with at most two decimals");
        }

        if (increase.signum() < 0 || increase.stripTrailingZeros().scale() > DECIMALS) {
            throw new IllegalArgumentException("chunks.price-increase must be zero or more, with at most two decimals");
        }
    }

    /** What the next chunk costs to an island that has bought this many. */
    BigDecimal priceAfter(int bought) {
        return price.add(increase.multiply(BigDecimal.valueOf(bought)));
    }

    // An odd side has a chunk in the middle, which is the one where the island is built.
    private static void requireSide(int side, String option) {
        if (side < 1 || side > LARGEST || side % 2 == 0) {
            throw new IllegalArgumentException(option + " must be an odd number from 1 to " + LARGEST);
        }
    }
}
