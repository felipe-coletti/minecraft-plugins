package io.github.felipecoletti.fcpermissions.domain;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ResolverTest {
    private final Map<String, Map<String, Boolean>> declared = new HashMap<>();
    private final Catalog catalog = new Catalog() {
        @Override
        public Set<String> names() {
            return declared.keySet();
        }

        @Override
        public Map<String, Boolean> children(String permission) {
            return declared.getOrDefault(permission, Map.of());
        }
    };

    @Test
    void laterGroupsWinAndThePlayerWinsOverAll() {
        Group weak = group("weak", Map.of("a", true, "b", true, "c", true));
        Group strong = group("strong", Map.of("b", false, "c", false));
        assertEquals(Map.of("a", true, "b", false, "c", true),
                resolve(List.of(weak, strong), Map.of("c", true)));
    }

    @Test
    void theMoreSpecificWinsWithinAGroup() {
        declare("x.a", "x.b", "x.y.a", "x.y.b", "xz.a");
        assertEquals(Map.of("x.*", true, "x.a", true, "x.b", false, "x.y.*", false, "x.y.a", false, "x.y.b", true),
                resolve(Map.of("x.*", true, "x.b", false, "x.y.*", false, "x.y.b", true)));
    }

    @Test
    void aStrongerGroupsWildcardWinsOverAWeakerGroupsName() {
        declare("x.a");
        assertEquals(Map.of("x.*", false, "x.a", false), resolve(
                List.of(group("weak", Map.of("x.a", true)), group("strong", Map.of("x.*", false))), Map.of()));
    }

    @Test
    void allowingGivesWhatItBringsAlong() {
        declared.put("staff", Map.of("kick", true, "hidden", false, "tools", true));
        declared.put("tools", Map.of("fly", true));
        assertEquals(Map.of("staff", true, "kick", false, "hidden", false, "tools", true, "fly", true),
                resolve(Map.of("staff", true, "kick", false)));
    }

    @Test
    void denyingNeverGives() {
        declared.put("staff", Map.of("kick", true, "restricted", false));
        assertEquals(Map.of("staff", false, "kick", false, "restricted", false), resolve(Map.of("staff", false)));
    }

    @Test
    void aDenialWinsWhereTwoDisagree() {
        declared.put("a", Map.of("shared", true));
        declared.put("b", Map.of("shared", false));
        assertEquals(false, resolve(Map.of("a", true, "b", true)).get("shared"));
        declared.put("b", Map.of("shared", true));
        assertEquals(false, resolve(Map.of("a", true, "b", false)).get("shared"));
        assertEquals(false, resolve(Map.of("a", false, "b", true)).get("shared"));
    }

    @Test
    void thePermissionsComeBeforeWhatTheyBringAlong() {
        declared.put("a", Map.of("m", true));
        declared.put("z", Map.of("a", true));
        assertEquals(List.of("z", "a", "m"),
                List.copyOf(Resolver.resolve(catalog, List.of(), names(Map.of("z", true, "m", false))).keySet()));
    }

    @Test
    void endsOnPermissionsThatBringEachOther() {
        declared.put("a", Map.of("b", true));
        declared.put("b", Map.of("a", false));
        assertEquals(Map.of("a", true, "b", false), resolve(Map.of("a", true)));
    }

    private void declare(String... permissions) {
        List.of(permissions).forEach(permission -> declared.put(permission, Map.of()));
    }

    private Map<String, Boolean> resolve(Map<String, Boolean> own) {
        return resolve(List.of(), own);
    }

    private Map<String, Boolean> resolve(List<Group> groups, Map<String, Boolean> own) {
        Map<String, Boolean> result = new HashMap<>();
        Resolver.resolve(catalog, groups, names(own)).forEach((name, value) -> result.put(name, value.allowed()));

        return result;
    }

    private static Group group(String name, Map<String, Boolean> permissions) {
        return new Group(name, Set.of(), names(permissions));
    }

    private static Map<PermissionName, Boolean> names(Map<String, Boolean> permissions) {
        Map<PermissionName, Boolean> names = new HashMap<>();
        permissions.forEach((name, allowed) -> names.put(new PermissionName(name), allowed));

        return names;
    }
}
