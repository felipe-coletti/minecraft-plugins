package io.github.felipecoletti.fcpermissions.domain;

import java.util.Map;
import java.util.Set;

/** What was given to a player: the groups and, over them, permissions of their own. */
public record Assignments(Set<String> groups, Map<PermissionName, Boolean> permissions) {
    public Assignments {
        groups = Set.copyOf(groups);
        permissions = Map.copyOf(permissions);
    }
}
