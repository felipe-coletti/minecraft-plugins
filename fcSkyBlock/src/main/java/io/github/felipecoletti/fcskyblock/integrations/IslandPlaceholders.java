package io.github.felipecoletti.fcskyblock.integrations;

import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;

import java.util.Optional;

/**
 * {@code %fcskyblock_owner%}, who owns the player's island, and {@code %fcskyblock_members%}, how many share it. Both
 * are empty without an island.
 */
public final class IslandPlaceholders extends PlaceholderExpansion {
    private final Server server;
    private final Islands islands;
    private final String version;

    public IslandPlaceholders(Server server, Islands islands, String version) {
        this.server = server;
        this.islands = islands;
        this.version = version;
    }

    @Override
    public String getIdentifier() {
        return "fcskyblock";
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

    /** Null, which PlaceholderAPI leaves as the text was, for an unknown placeholder or without a player. */
    @Override
    public String onRequest(OfflinePlayer player, String name) {
        if (player == null) {
            return null;
        }

        Optional<Island> island = islands.of(player.getUniqueId());

        return switch (name) {
            case "owner" -> island.map(own -> server.getOfflinePlayer(own.owner()).getName()).orElse("");
            case "members" -> island.map(own -> Integer.toString(own.size())).orElse("");
            default -> null;
        };
    }
}
