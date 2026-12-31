package io.github.felipecoletti.fcmines;

import io.github.felipecoletti.fcmines.domain.Area;
import io.github.felipecoletti.fcmines.domain.Arrival;
import io.github.felipecoletti.fcmines.domain.ClassicMine;
import io.github.felipecoletti.fcmines.domain.Mine;
import io.github.felipecoletti.fcmines.domain.Mines;
import io.github.felipecoletti.fcmines.domain.Mixture;
import io.github.felipecoletti.fcmines.domain.NaturalMine;
import io.github.felipecoletti.libraries.yaml.StrictYaml;
import org.bukkit.Material;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Reads {@code mines.yml}. */
final class MinesFile {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]+");
    private static final Set<String> CLASSIC =
            Set.of("mode", "world", "from", "to", "arrival", "blocks", "minutes", "refill-below");
    private static final Set<String> NATURAL =
            Set.of("mode", "world", "from", "to", "arrival", "ores", "meanwhile", "seconds");
    private static final String STONE = "stone";
    private static final int MAX_COORDINATE = 30_000_000;
    // A side this long is already 16 chunks, all kept loaded while the mine is filled.
    private static final int MAX_SIDE = 256;
    private static final long MAX_VOLUME = 1_000_000;
    private static final int MAX_MINUTES = 24 * 60;
    private static final int MAX_SECONDS = MAX_MINUTES * 60;

    private MinesFile() {
    }

    /** Throws an {@link IllegalArgumentException} that says what is wrong with the text. */
    static Mines parse(String text) {
        List<Mine> mines = new ArrayList<>();
        StrictYaml.read(text).forEach((name, content) -> mines.add(mine(String.valueOf(name), content)));

        return new Mines(mines);
    }

    private static Mine mine(String name, Object content) {
        if (!NAME.matcher(name).matches() || MineCommand.ACTIONS.contains(name)) {
            throw new IllegalArgumentException("the mine " + name + " needs a name with only a to z, 0 to 9, _ and -, "
                    + "other than " + String.join(" and ", MineCommand.ACTIONS));
        }

        Map<?, ?> parts = StrictYaml.map(content, name);
        String mode = String.valueOf(parts.get("mode"));

        if (!mode.equals("classic") && !mode.equals("natural")) {
            throw new IllegalArgumentException(name + " needs a mode, classic or natural");
        }

        boolean natural = mode.equals("natural");
        StrictYaml.map(content, name, natural ? NATURAL : CLASSIC);

        if (!(parts.get("world") instanceof String world)) {
            throw new IllegalArgumentException(name + " needs the name of its world");
        }

        Area area = Area.between(world, corner(parts.get("from"), name + ", from"),
                corner(parts.get("to"), name + ", to"));
        Arrival arrival = arrival(parts.get("arrival"), name);

        return natural ? natural(name, area, arrival, parts) : classic(name, area, arrival, parts);
    }

    private static Mine classic(String name, Area area, Arrival arrival, Map<?, ?> parts) {
        if (area.width() > MAX_SIDE || area.depth() > MAX_SIDE || area.volume() > MAX_VOLUME) {
            throw new IllegalArgumentException(name + " is too big: up to " + MAX_SIDE + " blocks to each side and "
                    + MAX_VOLUME + " in all");
        }

        return new ClassicMine(name, area, arrival, mixture(parts.get("blocks"), name),
                Duration.ofMinutes(whole(parts.get("minutes"), name + ", minutes", 1, MAX_MINUTES)),
                parts.containsKey("refill-below")
                        ? whole(parts.get("refill-below"), name + ", refill-below", 1, 99) : 0);
    }

    private static Mine natural(String name, Area area, Arrival arrival, Map<?, ?> parts) {
        Set<String> ores = StrictYaml.texts(parts.get("ores"), name + ", ores").stream()
                .map(ore -> block(ore, name)).collect(Collectors.toSet());

        if (ores.isEmpty()) {
            throw new IllegalArgumentException(name + " needs ores");
        }

        String meanwhile = parts.containsKey("meanwhile") ? block(parts.get("meanwhile"), name) : STONE;

        return new NaturalMine(name, area, arrival, ores, meanwhile,
                Duration.ofSeconds(whole(parts.get("seconds"), name + ", seconds", 1, MAX_SECONDS)));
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
        if (content instanceof List<?> list && list.size() == size && list.stream().allMatch(MinesFile::isCoordinate)) {
            return list.stream().map(number -> ((Number) number).doubleValue()).toList();
        }

        throw new IllegalArgumentException(place + " needs " + size + " numbers, as in the example");
    }

    private static boolean isCoordinate(Object content) {
        // False also for what is not a number, which compares as false with everything.
        return content instanceof Number number && Math.abs(number.doubleValue()) <= MAX_COORDINATE;
    }

    private static Mixture mixture(Object content, String name) {
        Map<String, Integer> parts = new LinkedHashMap<>();
        StrictYaml.map(content, name + ", blocks").forEach((key, value) -> {
            if (parts.put(block(key, name), whole(value, name + ", " + key, 1, 1_000_000)) != null) {
                throw new IllegalArgumentException(name + ": " + key + " is there twice");
            }
        });

        if (parts.isEmpty()) {
            throw new IllegalArgumentException(name + " needs blocks");
        }

        return new Mixture(parts);
    }

    /** The name of a block that players can't be inside of. */
    private static String block(Object content, String name) {
        Material material = Material.matchMaterial(String.valueOf(content));

        if (material == null || !material.isBlock() || !material.isSolid()) {
            throw new IllegalArgumentException(name + ": there is no solid block " + content);
        }

        return material.getKey().getKey();
    }

    private static int whole(Object content, String place, int min, int max) {
        if (content instanceof Integer number && number >= min && number <= max) {
            return number;
        }

        throw new IllegalArgumentException(place + ": \"" + content + "\" is not a whole number from " + min + " to "
                + max);
    }
}
