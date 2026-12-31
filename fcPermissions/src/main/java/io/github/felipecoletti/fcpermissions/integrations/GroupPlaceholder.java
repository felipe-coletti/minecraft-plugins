package io.github.felipecoletti.fcpermissions.integrations;

import io.github.felipecoletti.fcpermissions.domain.Access;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;

/** {@code %fcpermissions_group%}, the strongest group of the player. */
public final class GroupPlaceholder extends PlaceholderExpansion {
    private final Access access;
    private final String version;

    public GroupPlaceholder(Access access, String version) {
        this.access = access;
        this.version = version;
    }

    @Override
    public String getIdentifier() {
        return "fcpermissions";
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
        return player == null || !name.equals("group") ? null : access.groupsOf(player.getUniqueId()).getLast().name();
    }
}
