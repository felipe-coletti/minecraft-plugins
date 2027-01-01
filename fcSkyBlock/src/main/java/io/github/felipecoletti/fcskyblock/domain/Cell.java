package io.github.felipecoletti.fcskyblock.domain;

/** A place for one island. The world is a grid of them and each island is in the middle of its own. */
public record Cell(int x, int z) {
    /**
     * The side of a cell, in blocks. Not an option, because changing it would move every island.
     */
    public static final int SIZE = 512;

    // Puts the center of the cell in the middle of a chunk, so that a new island fits in a single one and has as many
    // chunks to each side.
    private static final int OFFSET = 8;

    /** The cell of the island with this number, from one on, in a spiral around the center of the world. */
    public static Cell of(long number) {
        if (number < 1) {
            throw new IllegalArgumentException("Islands are numbered from one: " + number);
        }

        if (number == 1) {
            return new Cell(0, 0);
        }

        long index = number - 1;
        int ring = (int) Math.ceil((Math.sqrt(number) - 1) / 2);
        int side = 2 * ring;
        long offset = index - (long) (side - 1) * (side - 1);
        int along = (int) (offset % side);

        return switch ((int) (offset / side)) {
            case 0 -> new Cell(ring, along + 1 - ring);
            case 1 -> new Cell(ring - 1 - along, ring);
            case 2 -> new Cell(-ring, ring - 1 - along);
            default -> new Cell(along + 1 - ring, -ring);
        };
    }

    /** The cell that a block is in. */
    public static Cell at(int blockX, int blockZ) {
        return new Cell(coordinate(blockX), coordinate(blockZ));
    }

    private static int coordinate(int block) {
        return Math.floorDiv(block - OFFSET + SIZE / 2, SIZE);
    }

    public int centerX() {
        return x * SIZE + OFFSET;
    }

    public int centerZ() {
        return z * SIZE + OFFSET;
    }

    /** The chunk of the island that a block is in. */
    Plot plotAt(int blockX, int blockZ) {
        return new Plot((blockX >> 4) - (centerX() >> 4), (blockZ >> 4) - (centerZ() >> 4));
    }

    /** The lowest x of the blocks of a chunk. */
    public int firstX(Plot plot) {
        return ((centerX() >> 4) + plot.x()) << 4;
    }

    /** The lowest z of the blocks of a chunk. */
    public int firstZ(Plot plot) {
        return ((centerZ() >> 4) + plot.z()) << 4;
    }
}
