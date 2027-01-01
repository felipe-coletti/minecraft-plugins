package io.github.felipecoletti.libraries.mines;

import java.util.List;

/**
 * The monsters that are born in a mine.
 *
 * @param kinds their names in the game, such as {@code zombie}. None for a mine without monsters
 * @param limit how many the mine has at a time
 */
public record Monsters(List<String> kinds, int limit) {
    public static final Monsters NONE = new Monsters(List.of(), 0);

    public Monsters {
        kinds = List.copyOf(kinds);
    }
}
