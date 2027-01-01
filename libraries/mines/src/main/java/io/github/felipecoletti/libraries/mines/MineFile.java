package io.github.felipecoletti.libraries.mines;

import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.places.Coordinates;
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

        Area area = Coordinates.area(options, name);

        return new MineEntry(name, area, Coordinates.place(options.get("arrival"), area.world(), name + ", arrival"),
                options);
    }
}
