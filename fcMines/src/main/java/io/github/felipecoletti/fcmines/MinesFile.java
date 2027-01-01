package io.github.felipecoletti.fcmines;

import io.github.felipecoletti.fcmines.domain.NaturalMine;
import io.github.felipecoletti.libraries.mines.MineEntry;
import io.github.felipecoletti.libraries.mines.MineFile;
import io.github.felipecoletti.libraries.mines.Mines;
import io.github.felipecoletti.libraries.yaml.StrictYaml;

import java.time.Duration;
import java.util.Set;
import java.util.stream.Collectors;

/** Reads {@code mines.yml}. */
final class MinesFile {
    private static final Set<String> OPTIONS = Set.of("ores", "meanwhile", "seconds");
    private static final String STONE = "stone";
    private static final int MAX_SECONDS = 24 * 60 * 60;

    private MinesFile() {
    }

    /** Throws an {@link IllegalArgumentException} that says what is wrong with the text. */
    static Mines<NaturalMine> parse(String text) {
        return MineFile.parse(text, OPTIONS, MinesFile::mine);
    }

    private static NaturalMine mine(MineEntry entry) {
        Set<String> ores = StrictYaml.texts(entry.options().get("ores"), entry.name() + ", ores").stream()
                .map(entry::block).collect(Collectors.toSet());

        if (ores.isEmpty()) {
            throw new IllegalArgumentException(entry.name() + " needs ores");
        }

        return new NaturalMine(entry.name(), entry.area(), entry.arrival(), entry.monsters(), ores,
                entry.has("meanwhile") ? entry.block(entry.options().get("meanwhile")) : STONE,
                Duration.ofSeconds(entry.whole("seconds", 1, MAX_SECONDS)));
    }
}
