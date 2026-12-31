package io.github.felipecoletti.fcshop.domain;

import java.util.List;
import java.util.Set;

/**
 * A way to turn items into others.
 *
 * @param ingredients for each one, the items that serve
 */
public record Recipe(List<Set<String>> ingredients, String result, int amount) {
}
