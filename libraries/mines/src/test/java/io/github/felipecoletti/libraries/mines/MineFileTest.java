package io.github.felipecoletti.libraries.mines;

import io.github.felipecoletti.libraries.places.Area;
import io.github.felipecoletti.libraries.places.Place;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MineFileTest {
    private static final String MINE = "world: w, from: [9, 9, 9], to: [0, 0, 0], arrival: [5.5, 10, 5, 90, 0]";

    @Test
    void readsWhatEveryMineHas() {
        Mines<Plain> mines = parse("b: {" + MINE + ", size: 3}\na: {" + MINE.replace("w,", "v,") + ", size: 4}");
        assertEquals(List.of("b", "a"), mines.all().stream().map(Plain::name).toList());
        Plain mine = mines.find("B").orElseThrow();
        assertEquals(new Plain("b", new Area("w", 0, 0, 0, 9, 9, 9), new Place("w", 5.5, 10, 5, 90, 0),
                Monsters.NONE, 3), mine);
        assertEquals(Optional.of(mine), mines.at("w", 9, 0, 9));
        assertEquals(Optional.empty(), mines.at("w", 9, 0, 10));
        assertEquals(List.of(), parse("# only comments").all());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "world: w, |''|needs the name of its world",
        "from: [9, 9, 9]|from: [9, 9]|from needs 3 numbers",
        "from: [9, 9, 9]|from: [9.5, 9, 9]|from needs whole numbers",
        "from: [9, 9, 9]|from: [.nan, 9, 9]|from needs 3 numbers",
        "to: [0, 0, 0]|to: [0, 0, 30000001]|to needs 3 numbers",
        "arrival: [5.5, 10, 5, 90, 0]|arrival: [5.5, 10, 5]|arrival needs 5 numbers",
        "world: w|world: w, monsters: [cow]|there is no monster cow",
        "world: w|world: w, monsters: [wither]|there is no monster wither",
        "world: w|world: w, monster-limit: 3|has monster-limit and no monsters",
        "world: w|world: w, monsters: [zombie], monster-limit: 0|is not a whole number",
        "world: w|word: w|which is none of arrival, from, monster-limit, monsters, size, to, world"
    })
    void saysWhatIsWrong(String right, String wrong, String reason) {
        assertTrue(MINE.contains(right));
        assertRefused(reason, "a: {" + MINE.replace(right, wrong) + ", size: 3}");
    }

    @Test
    void readsTheMonsters() {
        assertEquals(new Monsters(List.of("zombie", "cave_spider"), 5),
                parse("a: {" + MINE + ", size: 3, monsters: [zombie, cave_spider]}").all().getFirst().monsters());
        assertEquals(new Monsters(List.of("creeper"), 2),
                parse("a: {" + MINE + ", size: 3, monsters: [creeper], monster-limit: 2}").all().getFirst().monsters());
    }

    @Test
    void refusesMinesThatOverlapAndNamesThatAreActions() {
        String near = MINE.replace("[0, 0, 0]", "[12, 12, 12]");
        assertRefused("a and b overlap", "a: {" + MINE + ", size: 3}\nb: {" + near + ", size: 3}");
        assertRefused("other than refill and reload", "refill: {" + MINE + ", size: 3}");
    }

    @Test
    void knowsWhoArrivesInsideAnArea() {
        Plain mine = parse("a: {" + MINE + ", size: 3}").all().getFirst();
        assertFalse(mine.arrivesIn(mine.area()));
        assertTrue(mine.arrivesIn(new Area("w", 5, 10, 5, 5, 10, 5)), "the feet");
        assertTrue(mine.arrivesIn(new Area("w", 5, 11, 5, 5, 11, 5)), "the head");
        assertFalse(mine.arrivesIn(new Area("v", 5, 10, 5, 5, 10, 5)), "another world");
    }

    private static void assertRefused(String reason, String text) {
        String message = assertThrows(IllegalArgumentException.class, () -> parse(text)).getMessage();
        assertTrue(message.contains(reason), message);
    }

    private static Mines<Plain> parse(String text) {
        return MineFile.parse(text, Set.of("size"), entry ->
                new Plain(entry.name(), entry.area(), entry.arrival(), entry.monsters(), entry.whole("size", 1, 9)));
    }

    private record Plain(String name, Area area, Place arrival, Monsters monsters, int size) implements Mine {
    }
}
