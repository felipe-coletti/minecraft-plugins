package io.github.felipecoletti.fcpermissions.domain;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Keeps what was given to each player. A change is kept by the time its method returns. */
public interface PlayerStore {
    /** Gives the player this name, taking it from whoever had it before. */
    void rename(UUID player, String name);

    /** Finds who last joined with this name, whatever its case. */
    Optional<UUID> findByName(String name);

    /** Empty assignments for a player never seen. */
    Assignments load(UUID player);

    void addGroup(UUID player, String group);

    void removeGroup(UUID player, String group);

    void setPermission(UUID player, PermissionName permission, boolean allowed);

    void removePermission(UUID player, PermissionName permission);

    /** Every group that some player is in. */
    Set<String> groupsInUse();
}
