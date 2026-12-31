package io.github.felipecoletti.fcpermissions.storage;

import io.github.felipecoletti.fcpermissions.domain.Group;
import io.github.felipecoletti.fcpermissions.domain.Groups;
import io.github.felipecoletti.fcpermissions.domain.PermissionName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GroupsFileTest {
    @Test
    void readsTheGroupsInOrder() {
        Groups groups = GroupsFile.parse("""
                everyone:
                z-first:
                  inherits: [everyone]
                  allow: [A.b, 'c.*']
                  deny: [d]
                a_last:
                  inherits: [z-first]
                """);
        assertEquals(List.of("everyone", "z-first", "a_last"), groups.names());
        assertEquals("everyone", groups.everyone().name());
        assertEquals(Map.of(new PermissionName("a.b"), true, new PermissionName("c.*"), true,
                new PermissionName("d"), false), groups.find("Z-First").orElseThrow().permissions());
        assertEquals(List.of("everyone", "z-first", "a_last"),
                groups.withParents(groups.select(List.of("a_last"))).stream().map(Group::name).toList());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "''|at least one group",
        "[a]|the file is not written as in the example",
        "{a: {alow: [x]}}|\"alow\", which is none of",
        "{a: {allow: x}}|should be a list",
        "{a: {allow: [1]}}|should be a list",
        "{a: {allow: ['*']}}|\"*\" is not a permission",
        "{a: {deny: ['x.*.y']}}|\"x.*.y\" is not a permission",
        "{a: {allow: [x], deny: [X]}}|both allows and denies X",
        "{a: {inherits: [b]}, b: {}}|a inherits b, which must be a group above it",
        "{a: {inherits: [a]}}|must be a group above it",
        "{a: {}, a: {deny: [x]}}|duplicate key a",
        "{a: {deny: [x], deny: [y]}}|duplicate key deny",
        "{A b: {}}|needs a name with only"
    })
    void refusesWhatItDoesNotUnderstandAndSaysWhy(String text, String reason) {
        String message = assertThrows(IllegalArgumentException.class, () -> GroupsFile.parse(text)).getMessage();
        assertTrue(message.contains(reason), message);
    }

    @Test
    void readsTheFileThatComesWithThePlugin() throws IOException {
        try (InputStream file = GroupsFile.class.getResourceAsStream("/groups.yml")) {
            String text = new String(file.readAllBytes(), StandardCharsets.UTF_8);
            assertEquals(List.of("default", "moderator"), GroupsFile.parse(text).names());
        }
    }
}
