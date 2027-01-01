package io.github.felipecoletti.libraries.places;

import java.util.List;
import java.util.Map;

/**
 * Reads the places that the server's owner writes in a file, with the coordinates as the game shows them. Its methods
 * throw an {@link IllegalArgumentException}, which says what is wrong and where.
 */
public final class Coordinates {
    private static final int MAX_COORDINATE = 30_000_000;

    private Coordinates() {
    }

    /** The box between {@code from} and {@code to}, in {@code world}. {@code name} is whose options they are. */
    public static Area area(Map<?, ?> options, String name) {
        if (!(options.get("world") instanceof String world)) {
            throw new IllegalArgumentException(name + " needs the name of its world");
        }

        return Area.between(world, corner(options.get("from"), name + ", from"),
                corner(options.get("to"), name + ", to"));
    }

    /** A list of x, y, z, yaw and pitch. {@code what} is the name of the place in the message. */
    public static Place place(Object content, String world, String what) {
        List<Double> numbers = numbers(content, what, 5);

        return new Place(world, numbers.get(0), numbers.get(1), numbers.get(2), numbers.get(3).floatValue(),
                numbers.get(4).floatValue());
    }

    private static int[] corner(Object content, String what) {
        List<Double> numbers = numbers(content, what, 3);

        if (numbers.stream().anyMatch(number -> number != Math.rint(number))) {
            throw new IllegalArgumentException(what + " needs whole numbers");
        }

        return numbers.stream().mapToInt(Double::intValue).toArray();
    }

    private static List<Double> numbers(Object content, String what, int size) {
        if (content instanceof List<?> list && list.size() == size
                && list.stream().allMatch(Coordinates::isCoordinate)) {
            return list.stream().map(number -> ((Number) number).doubleValue()).toList();
        }

        throw new IllegalArgumentException(what + " needs " + size + " numbers, as in the example");
    }

    private static boolean isCoordinate(Object content) {
        // False also for what is not a number, which compares as false with everything.
        return content instanceof Number number && Math.abs(number.doubleValue()) <= MAX_COORDINATE;
    }
}
