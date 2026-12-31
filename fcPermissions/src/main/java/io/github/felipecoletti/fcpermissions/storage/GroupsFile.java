package io.github.felipecoletti.fcpermissions.storage;

import io.github.felipecoletti.fcpermissions.domain.Group;
import io.github.felipecoletti.fcpermissions.domain.Groups;
import io.github.felipecoletti.fcpermissions.domain.PermissionName;
import io.github.felipecoletti.libraries.yaml.StrictYaml;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Reads {@code groups.yml}. Anything it doesn't understand is an error, never skipped: it could be a denial.
 */
public final class GroupsFile {
    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]+");
    private static final Set<String> KEYS = Set.of("inherits", "allow", "deny");

    private GroupsFile() {
    }

    /** Throws an {@link IllegalArgumentException} that says what is wrong with the text. */
    public static Groups parse(String text) {
        List<Group> groups = new ArrayList<>();
        StrictYaml.read(text).forEach((name, group) -> groups.add(group(String.valueOf(name), group)));

        return new Groups(groups);
    }

    private static Group group(String name, Object content) {
        String place = "the group " + name;

        if (!NAME.matcher(name).matches()) {
            throw new IllegalArgumentException(place + " needs a name with only a to z, 0 to 9, _ and -");
        }

        Map<?, ?> parts = StrictYaml.map(content, place, KEYS);
        Map<PermissionName, Boolean> permissions = new HashMap<>();

        for (boolean allowed : List.of(true, false)) {
            for (String permission : StrictYaml.texts(parts.get(allowed ? "allow" : "deny"), place)) {
                Boolean other = permissions.put(permission(permission, place), allowed);

                if (other != null && other != allowed) {
                    throw new IllegalArgumentException(place + " both allows and denies " + permission);
                }
            }
        }

        return new Group(name, Set.copyOf(StrictYaml.texts(parts.get("inherits"), place)), permissions);
    }

    private static PermissionName permission(String text, String place) {
        try {
            return new PermissionName(text);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("in " + place + ", " + exception.getMessage(), exception);
        }
    }
}
