package io.github.felipecoletti.fcpermissions.domain;

import java.util.Map;
import java.util.Set;

/** The permissions that the plugins of the server declare. */
public interface Catalog {
    Set<String> names();

    /** What a permission brings along when it is allowed. Empty for one that isn't declared. */
    Map<String, Boolean> children(String permission);
}
