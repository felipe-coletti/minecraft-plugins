package io.github.felipecoletti.fcpermissions.domain;

import java.util.Map;
import java.util.Set;

/**
 * A group of players.
 *
 * @param parents the groups whose permissions it also has
 * @param permissions what it allows, true, and denies, false
 */
public record Group(String name, Set<String> parents, Map<PermissionName, Boolean> permissions) {
    public Group {
        parents = Set.copyOf(parents);
        permissions = Map.copyOf(permissions);
    }
}
