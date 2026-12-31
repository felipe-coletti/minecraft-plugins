package io.github.felipecoletti.fcpermissions.domain;

import java.util.Optional;

/**
 * Whether a permission is allowed and who decided it.
 *
 * @param group empty when it was given to the player directly
 */
public record Decision(boolean allowed, Optional<String> group) {
}
