package io.github.felipecoletti.fcpermissions.domain;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The groups, from the weakest to the strongest: where two disagree about a permission, the later one wins.
 *
 * <p>A group only inherits from earlier ones, so it always wins over its parents and there are no cycles.
 */
public final class Groups {
    private final Map<String, Group> byName = new LinkedHashMap<>();

    public Groups(List<Group> groups) {
        if (groups.isEmpty()) {
            throw new IllegalArgumentException("there must be at least one group, the one of every player");
        }

        for (Group group : groups) {
            for (String parent : group.parents()) {
                if (!byName.containsKey(parent)) {
                    throw new IllegalArgumentException("the group " + group.name() + " inherits " + parent
                            + ", which must be a group above it");
                }
            }

            if (byName.putIfAbsent(group.name(), group) != null) {
                throw new IllegalArgumentException("two groups are named " + group.name());
            }
        }
    }

    /** The group that every player is in. */
    public Group everyone() {
        return byName.values().iterator().next();
    }

    public Optional<Group> find(String name) {
        return Optional.ofNullable(byName.get(name.toLowerCase(Locale.ROOT)));
    }

    public List<String> names() {
        return List.copyOf(byName.keySet());
    }

    /** The groups with these names, from the weakest to the strongest. Leaves out the names that have no group. */
    public List<Group> select(Collection<String> names) {
        return byName.values().stream().filter(group -> names.contains(group.name())).toList();
    }

    /** These groups and all they inherit, from the weakest to the strongest. */
    public List<Group> withParents(Collection<Group> groups) {
        Set<String> names = new HashSet<>();
        groups.forEach(group -> names.add(group.name()));

        // From the last to the first, each parent comes after all that may inherit from it.
        for (Group group : List.copyOf(byName.values()).reversed()) {
            if (names.contains(group.name())) {
                names.addAll(group.parents());
            }
        }

        return select(names);
    }
}
