package io.github.felipecoletti.fcrankup.integrations;

import io.github.felipecoletti.fcrankup.domain.Ladder;
import io.github.felipecoletti.fcrankup.domain.Rank;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

import java.util.Optional;

/**
 * {@code %fcrankup_rank%}, {@code %fcrankup_next%}, {@code %fcrankup_cost%}, the cost of the next rank as players see
 * it, and {@code %fcrankup_progress%}, how much of it the player has, from 0 to 100.
 *
 * <p>At the last rank, the next one and its cost are empty and the progress is 100.
 */
public final class RankPlaceholders extends PlaceholderExpansion {
    private final Ladder ladder;
    private final VaultServices vault;
    private final String version;

    public RankPlaceholders(Ladder ladder, VaultServices vault, String version) {
        this.ladder = ladder;
        this.vault = vault;
        this.version = version;
    }

    @Override
    public String getIdentifier() {
        return "fcrankup";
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

    /**
     * Null, which PlaceholderAPI leaves as the text was, for an unknown placeholder or a player who is offline:
     * reading their groups could make the server wait for a database.
     */
    @Override
    public String onRequest(OfflinePlayer player, String name) {
        if (player == null || !player.isOnline()) {
            return null;
        }

        Optional<Rank> current = ladder.current(vault.groups(player));
        Optional<Rank> next = ladder.after(current);

        return switch (name) {
            case "rank" -> ladder.name(current);
            case "next" -> next.map(Rank::name).orElse("");
            case "cost" -> next.map(rank -> vault.money().format(rank.cost())).orElse("");
            case "progress" -> Integer.toString(next.map(rank -> progress(player, rank)).orElse(100));
            default -> null;
        };
    }

    // Rounded down, so 100 always means the player can pay.
    private int progress(OfflinePlayer player, Rank next) {
        return (int) Math.clamp(Math.floor(vault.money().balance(player) / next.cost().doubleValue() * 100), 0, 100);
    }
}
