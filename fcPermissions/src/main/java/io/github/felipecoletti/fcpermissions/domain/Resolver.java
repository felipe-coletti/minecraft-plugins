package io.github.felipecoletti.fcpermissions.domain;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SequencedMap;
import java.util.Set;

/**
 * Turns what was given to a player into a decision for each permission.
 *
 * <p>Later groups win over earlier ones and the player's own permissions win over every group. Within one of them,
 * from the weakest to the strongest: a wildcard, a longer wildcard, what a named permission brings along and the
 * named permission itself. At the same strength, a denial wins.
 */
final class Resolver {
    private final Catalog catalog;
    private final Map<String, Decision> decisions = new HashMap<>();

    private Resolver(Catalog catalog) {
        this.catalog = catalog;
    }

    /**
     * The decisions, each permission before the ones it brings along: the server goes through them in order and
     * applies what each brings along again, so the last word on a permission must come after.
     */
    static Map<String, Decision> resolve(Catalog catalog, List<Group> groups, Map<PermissionName, Boolean> own) {
        Resolver resolver = new Resolver(catalog);
        groups.forEach(group -> resolver.apply(group.permissions(), Optional.of(group.name())));
        resolver.apply(own, Optional.empty());

        return resolver.ordered();
    }

    private void apply(Map<PermissionName, Boolean> permissions, Optional<String> group) {
        permissions.keySet().stream()
                .filter(PermissionName::isWildcard)
                .sorted(Comparator.comparingInt(name -> name.text().length()))
                .forEach(wildcard -> {
                    Set<String> covered = new HashSet<>(Set.of(wildcard.text()));
                    catalog.names().stream().filter(wildcard::covers).forEach(covered::add);
                    Decision decision = new Decision(permissions.get(wildcard), group);
                    decideChildren(covered, decision);
                    covered.forEach(name -> decisions.put(name, decision));
                });

        Decision allowed = new Decision(true, group);
        Decision denied = new Decision(false, group);
        decideChildren(named(permissions, true), allowed);
        decideChildren(named(permissions, false), denied);
        named(permissions, true).forEach(name -> decisions.put(name, allowed));
        named(permissions, false).forEach(name -> decisions.put(name, denied));
    }

    private static Set<String> named(Map<PermissionName, Boolean> permissions, boolean allowed) {
        Set<String> names = new HashSet<>();

        permissions.forEach((name, value) -> {
            if (!name.isWildcard() && value == allowed) {
                names.add(name.text());
            }
        });

        return names;
    }

    // Unlike in the server, denying a permission denies all it brings along, even what it would turn off: a denial
    // never gives anything.
    private void decideChildren(Set<String> names, Decision decision) {
        Map<String, Boolean> children = new HashMap<>();
        names.forEach(name -> collect(name, true, children));
        children.forEach((child, allowed) ->
                decisions.put(child, new Decision(decision.allowed() && allowed, decision.group())));
    }

    private void collect(String name, boolean allowed, Map<String, Boolean> found) {
        catalog.children(name).forEach((child, value) -> {
            boolean childAllowed = value == allowed;
            Boolean known = found.get(child);

            // Again only when it turns into a denial, which also ends on children that go around in circles.
            if (known == null || known && !childAllowed) {
                found.put(child, childAllowed);
                collect(child, childAllowed, found);
            }
        });
    }

    private Map<String, Decision> ordered() {
        SequencedMap<String, Decision> parentsFirst = new LinkedHashMap<>();
        Set<String> visited = new HashSet<>();
        decisions.keySet().forEach(name -> visit(name, visited, parentsFirst));

        return parentsFirst;
    }

    private void visit(String name, Set<String> visited, SequencedMap<String, Decision> parentsFirst) {
        if (visited.add(name)) {
            catalog.children(name).keySet().forEach(child -> visit(child, visited, parentsFirst));
            parentsFirst.putFirst(name, decisions.get(name));
        }
    }
}
