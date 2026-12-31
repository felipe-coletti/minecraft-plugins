package io.github.felipecoletti.fcpermissions.storage;

import io.github.felipecoletti.fcpermissions.domain.Group;
import io.github.felipecoletti.fcpermissions.domain.Groups;
import io.github.felipecoletti.fcpermissions.domain.PermissionName;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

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
        // The server's own configuration class would keep only the last of two groups with the same name.
        LoaderOptions options = new LoaderOptions();
        options.setAllowDuplicateKeys(false);
        Object content;

        try {
            content = new Yaml(new SafeConstructor(options)).load(text);
        } catch (YAMLException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }

        List<Group> groups = new ArrayList<>();
        map(content, "the file").forEach((name, group) -> groups.add(group(String.valueOf(name), group)));

        return new Groups(groups);
    }

    private static Group group(String name, Object content) {
        String place = "the group " + name;

        if (!NAME.matcher(name).matches()) {
            throw new IllegalArgumentException(place + " needs a name with only a to z, 0 to 9, _ and -");
        }

        Map<?, ?> parts = map(content, place);

        for (Object key : parts.keySet()) {
            if (!KEYS.contains(String.valueOf(key))) {
                throw new IllegalArgumentException(place + " has \"" + key + "\", which is none of inherits, allow "
                        + "and deny");
            }
        }

        Map<PermissionName, Boolean> permissions = new HashMap<>();

        for (boolean allowed : List.of(true, false)) {
            for (String permission : list(parts.get(allowed ? "allow" : "deny"), place)) {
                Boolean other = permissions.put(permission(permission, place), allowed);

                if (other != null && other != allowed) {
                    throw new IllegalArgumentException(place + " both allows and denies " + permission);
                }
            }
        }

        return new Group(name, Set.copyOf(list(parts.get("inherits"), place)), permissions);
    }

    private static PermissionName permission(String text, String place) {
        try {
            return new PermissionName(text);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("in " + place + ", " + exception.getMessage(), exception);
        }
    }

    private static Map<?, ?> map(Object content, String place) {
        return switch (content) {
            case null -> Map.of();
            case Map<?, ?> map -> map;
            default -> throw new IllegalArgumentException(place + " is not written as in the example");
        };
    }

    private static List<String> list(Object content, String place) {
        return switch (content) {
            case null -> List.of();
            case List<?> list when list.stream().allMatch(String.class::isInstance) ->
                    list.stream().map(String.class::cast).toList();
            default -> throw new IllegalArgumentException(place + " has something that should be a list of names");
        };
    }
}
