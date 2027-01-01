package io.github.felipecoletti.libraries.places;

/** A box of blocks in a world, with both corners in it. */
public record Area(String world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
    /** The box between any two opposite corners. */
    public static Area between(String world, int[] from, int[] to) {
        return new Area(world, Math.min(from[0], to[0]), Math.min(from[1], to[1]), Math.min(from[2], to[2]),
                Math.max(from[0], to[0]), Math.max(from[1], to[1]), Math.max(from[2], to[2]));
    }

    public long volume() {
        return (long) width() * height() * depth();
    }

    public int width() {
        return maxX - minX + 1;
    }

    public int height() {
        return maxY - minY + 1;
    }

    public int depth() {
        return maxZ - minZ + 1;
    }

    public boolean contains(String otherWorld, int x, int y, int z) {
        return world.equals(otherWorld) && minX <= x && x <= maxX && minY <= y && y <= maxY && minZ <= z && z <= maxZ;
    }

    public boolean overlaps(Area other) {
        return world.equals(other.world) && minX <= other.maxX && other.minX <= maxX && minY <= other.maxY
                && other.minY <= maxY && minZ <= other.maxZ && other.minZ <= maxZ;
    }
}
