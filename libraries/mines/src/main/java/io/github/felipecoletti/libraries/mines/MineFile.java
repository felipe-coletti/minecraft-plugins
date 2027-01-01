package io.github.felipecoletti.libraries.mines;

import io.github.felipecoletti.libraries.yaml.StrictYaml;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Reads a file of mines. What every mine has is read here and the rest by its plugin. */
public final class MineFile {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]+");
    private static final Set<String> COMMON = Set.of("world", "from", "to", "arrival");
    private static final int MAX_COORDINATE = 30_000_000;

    private MineFile() {
    }

    /**
     * Throws an {@link IllegalArgumentException} that says what is wrong with the text.
     *
     * @param options the names of what only the mines of this plugin have
     */
    public static <M extends Mine> Mines<M> parse(String text, Set<String> options, Function<MineEntry, M> reader) {
        Set<String> known = new HashSet<>(COMMON);
        known.addAll(options);
        List<M> mines = new ArrayList<>();
        StrictYaml.read(text).forEach((name, content) ->
                mines.add(reader.apply(entry(String.valueOf(name), content, known))));

        return new Mines<>(mines);
    }

    private static MineEntry entry(String name, Object content, Set<String> known) {
        if (!NAME.matcher(name).matches() || MineCommand.ACTIONS.contains(name)) {
            throw new IllegalArgumentException("the mine " + name + " needs a name with only a to z, 0 to 9, _ and -, "
                    + "other than " + String.join(" and ", MineCommand.ACTIONS));
        }

        Map<?, ?> options = StrictYaml.map(content, name, known);

        if (!(options.get("world") instanceof String world)) {
            throw new IllegalArgumentException(name + " needs the name of its world");
        }

        Area area = Area.between(world, corner(options.get("from"), name + ", from"),
                corner(options.get("to"), name + ", to"));

        return new MineEntry(name, area, arrival(options.get("arrival"), name), options);
    }

    private static int[] corner(Object content, String place) {
        List<Double> numbers = numbers(content, place, 3);

        if (numbers.stream().anyMatch(number -> number != Math.rint(number))) {
            throw new IllegalArgumentException(place + " needs whole numbers");
        }

        return numbers.stream().mapToInt(Double::intValue).toArray();
    }

    private static Arrival arrival(Object content, String name) {
        List<Double> numbers = numbers(content, name + ", arrival", 5);

        return new Arrival(numbers.get(0), numbers.get(1), numbers.get(2), numbers.get(3).floatValue(),
                numbers.get(4).floatValue());
    }

    private static List<Double> numbers(Object content, String place, int size) {
        if (content instanceof List<?> list && list.size() == size && list.stream().allMatch(MineFile::isCoordinate)) {
            return list.stream().map(number -> ((Number) number).doubleValue()).toList();
        }

        throw new IllegalArgumentException(place + " needs " + size + " numbers, as in the example");
    }

    private static boolean isCoordinate(Object content) {
        // False also for what is not a number, which compares as false with everything.
        return content instanceof Number number && Math.abs(number.doubleValue()) <= MAX_COORDINATE;
    }
}
