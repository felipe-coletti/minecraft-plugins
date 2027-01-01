package io.github.felipecoletti.fcminesclassic.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.random.RandomGenerator;

/** The blocks of a mine and how many parts of it each one is. */
public record Mixture(Map<String, Integer> parts) {
    public Mixture {
        parts = Collections.unmodifiableMap(new LinkedHashMap<>(parts));

        if (parts.isEmpty() || parts.values().stream().anyMatch(part -> part < 1)) {
            throw new IllegalArgumentException("a mixture needs blocks, each with at least one part");
        }
    }

    public String pick(RandomGenerator random) {
        int left = random.nextInt(parts.values().stream().mapToInt(Integer::intValue).sum());

        for (Map.Entry<String, Integer> part : parts.entrySet()) {
            left -= part.getValue();

            if (left < 0) {
                return part.getKey();
            }
        }

        throw new IllegalStateException("The parts don't add up");
    }
}
