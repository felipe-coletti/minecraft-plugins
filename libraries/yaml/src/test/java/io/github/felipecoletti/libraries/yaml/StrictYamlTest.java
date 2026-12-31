package io.github.felipecoletti.libraries.yaml;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StrictYamlTest {
    @Test
    void readsInOrder() {
        Map<?, ?> file = StrictYaml.read("z: { a: [x, y] }\na:\n");
        assertEquals("[z, a]", file.keySet().toString());
        assertEquals(List.of("x", "y"), StrictYaml.texts(StrictYaml.map(file.get("z"), "z", Set.of("a")).get("a"), "z"));
        assertEquals(Map.of(), StrictYaml.map(file.get("a"), "a"));
        assertEquals(Map.of(), StrictYaml.read(""));
        assertEquals(List.of(), StrictYaml.texts(null, "a"));
    }

    @Test
    void saysWhatIsWrong() {
        refuses("duplicate key a", () -> StrictYaml.read("a: 1\na: 2"));
        refuses("while parsing", () -> StrictYaml.read("a: ["));
        refuses("the file is not written as in the example", () -> StrictYaml.read("[a]"));
        refuses("x has \"c\", which is none of a, b", () -> StrictYaml.map(Map.of("c", 1), "x", Set.of("b", "a")));
        refuses("x has something that should be a list", () -> StrictYaml.texts(List.of(1), "x"));
        refuses("x has something that should be a list", () -> StrictYaml.texts("a", "x"));
    }

    private static void refuses(String reason, Executable reading) {
        String message = assertThrows(IllegalArgumentException.class, reading).getMessage();
        assertTrue(message.contains(reason), message);
    }
}
