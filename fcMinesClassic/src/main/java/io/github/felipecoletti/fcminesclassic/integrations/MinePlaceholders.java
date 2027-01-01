package io.github.felipecoletti.fcminesclassic.integrations;

import io.github.felipecoletti.fcminesclassic.domain.ClassicMine;
import io.github.felipecoletti.fcminesclassic.domain.Refills;
import io.github.felipecoletti.libraries.mines.TimeText;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.Optional;
import java.util.function.Function;

/**
 * {@code %fcminesclassic_time_<mine>%}, until a mine is filled again, and {@code %fcminesclassic_left_<mine>%}, in
 * percent.
 */
public final class MinePlaceholders extends PlaceholderExpansion {
    private final Refills refills;
    private final String version;

    public MinePlaceholders(Refills refills, String version) {
        this.refills = refills;
        this.version = version;
    }

    @Override
    public String getIdentifier() {
        return "fcminesclassic";
    }

    @Override
    public String getAuthor() {
        return "Felipe Coletti";
    }

    @Override
    public String getVersion() {
        return version;
    }

    /** Stays registered when PlaceholderAPI reloads. */
    @Override
    public boolean persist() {
        return true;
    }

    /** Null, which PlaceholderAPI leaves as the text was, for an unknown placeholder. */
    @Override
    public String onRequest(OfflinePlayer player, String name) {
        return answer(name, "time_", mine -> TimeText.of(refills.timeLeft(mine)))
                .or(() -> answer(name, "left_", mine -> String.valueOf(refills.percentLeft(mine))))
                .orElse(null);
    }

    private Optional<String> answer(String name, String prefix, Function<ClassicMine, String> value) {
        return name.startsWith(prefix)
                ? refills.mines().find(name.substring(prefix.length())).map(value)
                : Optional.empty();
    }
}
