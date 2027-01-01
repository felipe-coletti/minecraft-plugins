package io.github.felipecoletti.libraries.mines;

import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.places.Coordinates;
import io.github.felipecoletti.libraries.places.Place;
import io.github.felipecoletti.libraries.yaml.StrictYaml;

import org.bukkit.entity.Enemy;
import org.bukkit.entity.EntityType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;

/** Reads a file of mines. What every mine has is read here and the rest by its plugin. */
public final class MineFile {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]+");
    private static final String MONSTERS = "monsters";
    private static final String LIMIT = "monster-limit";
    private static final Set<String> COMMON = Set.of("world", "from", "to", "arrival", MONSTERS, LIMIT);

    private static final int DEFAULT_LIMIT = 5;
    private static final int MAX_LIMIT = 50;
    // Bosses, which would be seen by the whole server and are too big for a mine.
    private static final Set<EntityType> BOSSES = Set.of(EntityType.ENDER_DRAGON, EntityType.WITHER);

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

        Place arrival = Coordinates.place(options.get("arrival"), area.world(), name + ", arrival");
        MineEntry entry = new MineEntry(name, area, arrival, Monsters.NONE, options);

        return new MineEntry(name, area, arrival, monsters(entry), options);
    }

    private static Monsters monsters(MineEntry entry) {
        List<String> kinds = StrictYaml.texts(entry.options().get(MONSTERS), entry.name() + ", " + MONSTERS);

        if (kinds.isEmpty()) {
            if (entry.has(LIMIT)) {
                throw new IllegalArgumentException(entry.name() + " has " + LIMIT + " and no " + MONSTERS);
            }

            return Monsters.NONE;
        }

        for (String kind : kinds) {
            if (!isMonster(kind)) {
                throw new IllegalArgumentException(entry.name() + ": there is no monster " + kind + " for a mine");
            }
        }

        return new Monsters(kinds, entry.has(LIMIT) ? entry.whole(LIMIT, 1, MAX_LIMIT) : DEFAULT_LIMIT);
    }

    private static boolean isMonster(String name) {
        return Arrays.stream(EntityType.values()).anyMatch(type -> type.name().toLowerCase(Locale.ROOT).equals(name)
                && type.getEntityClass() != null && Enemy.class.isAssignableFrom(type.getEntityClass())
                && !BOSSES.contains(type));
    }
}
