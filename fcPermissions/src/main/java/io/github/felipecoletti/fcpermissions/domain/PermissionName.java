package io.github.felipecoletti.fcpermissions.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * A permission as it is given: one, such as {@code fcfly.fly}, or every one that starts the same, such as
 * {@code fcfly.*}.
 */
public record PermissionName(String text) {
    // No * alone: it would give what no one thought of, today or after the next plugin. That is what operators are for.
    private static final Pattern VALID = Pattern.compile("[^\\s*]+(\\.\\*)?");

    public PermissionName {
        // The server doesn't tell them apart by case.
        text = text.toLowerCase(Locale.ROOT);

        if (!VALID.matcher(text).matches()) {
            throw new IllegalArgumentException("\"" + text + "\" is not a permission: write one like fcfly.fly or, "
                    + "for all that start the same, fcfly.*");
        }
    }

    public boolean isWildcard() {
        return text.endsWith(".*");
    }

    public boolean covers(String permission) {
        return isWildcard() ? permission.startsWith(text.substring(0, text.length() - 1)) : permission.equals(text);
    }
}
