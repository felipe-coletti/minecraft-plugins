package io.github.felipecoletti.fcpermissions;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.OfflinePlayer;
import org.bukkit.permissions.PermissionDefault;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.MessageTarget;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The plugin as the staff, a player and another plugin meet it, on a simulated server. */
class PermissionsPluginTest {
    private static final String GROUPS = """
            default:
              allow: [chat.write]
            builder:
              allow: ['build.*']
              deny: [build.lava]
            jailed:
              deny: [chat.write, 'build.*', free]
            """;

    private ServerMock server;
    private PermissionsPlugin plugin;
    private Permission vault;
    private PlayerMock alice;

    @BeforeEach
    void startServer() throws IOException {
        server = MockBukkit.mock();
        MockBukkit.createMockPlugin("Vault");
        declare("build.place", PermissionDefault.OP, Map.of());
        declare("build.lava", PermissionDefault.OP, Map.of());
        declare("free", PermissionDefault.TRUE, Map.of());
        plugin = MockBukkit.load(PermissionsPlugin.class);
        vault = server.getServicesManager().load(Permission.class);
        alice = server.addPlayer("Alice");
        assertEquals("", reload(GROUPS));
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void givesWhatTheGroupsSay() {
        assertTrue(alice.hasPermission("chat.write"));
        assertFalse(alice.hasPermission("build.place"));

        assertEquals("Alice is now in the group builder.", run("perm add alice Builder").replace("alice", "Alice"));
        assertTrue(alice.hasPermission("build.place"));
        assertFalse(alice.hasPermission("build.lava"));

        run("perm add Alice jailed");
        assertFalse(alice.hasPermission("build.place"));
        assertFalse(alice.hasPermission("chat.write"));
        assertFalse(alice.hasPermission("free"));

        run("perm remove Alice jailed");
        assertTrue(alice.hasPermission("build.place"));
        assertTrue(alice.hasPermission("free"));
    }

    @Test
    void aDenialAlsoHoldsForAnOperator() {
        alice.setOp(true);
        assertTrue(alice.hasPermission("build.lava"));
        run("perm add Alice builder");
        assertFalse(alice.hasPermission("build.lava"));
    }

    @Test
    void aDenialHoldsAgainstWhatAnotherPermissionBringsAlong() {
        declare("a", PermissionDefault.OP, Map.of("m", true));
        declare("m", PermissionDefault.OP, Map.of());
        declare("z", PermissionDefault.OP, Map.of("m", true));
        run("perm deny Alice m");
        run("perm allow Alice a");
        run("perm allow Alice z");
        assertTrue(alice.hasPermission("a"));
        assertTrue(alice.hasPermission("z"));
        assertFalse(alice.hasPermission("m"));
    }

    @Test
    void aPlayersOwnPermissionsWinUntilUnset() {
        assertEquals("build.lava is now allowed to Alice.", run("perm allow Alice build.lava"));
        run("perm add Alice builder");
        assertTrue(alice.hasPermission("build.lava"));
        run("perm deny Alice build.lava");
        assertFalse(alice.hasPermission("build.lava"));
        run("perm remove Alice builder");
        run("perm unset Alice build.lava");
        assertFalse(alice.isPermissionSet("build.lava") && alice.hasPermission("build.lava"));
        assertEquals("Nothing to change: it already was like that.", run("perm unset Alice build.lava"));
    }

    @Test
    void aWildcardCoversPluginsThatStartLater() {
        run("perm add Alice builder");
        declare("build.new", PermissionDefault.OP, Map.of());
        MockBukkit.createMockPlugin("Later");
        assertTrue(alice.hasPermission("build.new"));
    }

    @Test
    void aWildcardNeverGivesWhatAnotherPlayerHas() {
        PlayerMock bob = server.addPlayer("Bob");
        run("perm allow Bob secret");
        run("perm allow Alice fcpermissions.*");
        assertTrue(alice.hasPermission("fcpermissions.admin"));
        assertTrue(bob.hasPermission("secret"));
        assertFalse(alice.hasPermission("secret"));
    }

    @Test
    void onlyWhoIsAllowedChangesPermissions() {
        alice.performCommand("perm allow Alice fcpermissions.admin");
        assertFalse(alice.hasPermission("fcpermissions.admin"));
    }

    @Test
    void refusesAndSaysWhy() {
        assertEquals("Carol has never joined this server.", run("perm add Carol builder"));
        assertEquals("There is no group owner in groups.yml.", run("perm add Alice owner"));
        assertEquals("Every player is in the group default.", run("perm remove Alice default"));
        assertTrue(run("perm allow Alice *").startsWith("\"*\" is not a permission."));
        assertTrue(run("perm allow Alice build.palce").endsWith("check the spelling."));
        assertFalse(alice.hasPermission("build.place"));
    }

    @Test
    void saysWhoDecided() {
        run("perm add Alice builder");
        assertEquals("Alice doesn't have build.lava.\nIt comes from the group builder.",
                run("perm check Alice build.lava"));
        run("perm allow Alice build.lava");
        assertEquals("Alice has build.lava.\nIt was given to the player directly.",
                run("perm check Alice build.lava"));
        assertEquals("Alice has free.\nNothing here decides it: it is the default or comes from another plugin.",
                run("perm check Alice free"));
        assertEquals("Groups of Alice: default, builder\n- build.lava allowed", run("perm player Alice"));
    }

    @Test
    void aWrongFileChangesNothing() throws IOException {
        run("perm add Alice jailed");
        assertTrue(reload("default: {alow: [x]}").startsWith("Nothing changed. In groups.yml, the group default has"));
        assertFalse(alice.hasPermission("free"));

        assertEquals("", reload("default: {}"));
        assertTrue(alice.hasPermission("free"));
        assertEquals("Groups of Alice: default\nGroups that no longer exist: jailed", run("perm player Alice"));
        assertEquals("Alice is no longer in the group jailed.", run("perm remove Alice jailed"));
    }

    @Test
    void doesNotStartWithAWrongFile() throws IOException {
        Files.writeString(plugin.getDataFolder().toPath().resolve("groups.yml"), "default: [");
        server.getPluginManager().disablePlugin(plugin);
        server.getPluginManager().enablePlugin(plugin);
        assertFalse(plugin.isEnabled());
    }

    @Test
    void takesEverythingBackWhenDisabled() {
        run("perm allow Alice build.lava");
        server.getPluginManager().disablePlugin(plugin);
        assertFalse(alice.hasPermission("build.lava"));
        server.getPluginManager().enablePlugin(plugin);
        assertTrue(alice.hasPermission("build.lava"));
    }

    @Test
    void holdsForWhoLeft() {
        run("perm add Alice builder");
        alice.disconnect();
        assertTrue(vault.playerHas("world", alice, "build.place"));
        assertFalse(vault.playerHas("world", alice, "build.lava"));
        assertTrue(vault.playerHas("world", alice, "free"));
        assertTrue(vault.playerAddGroup("world", alice, "jailed"));
        alice.reconnect();
        assertFalse(alice.hasPermission("build.place"));
    }

    @Test
    void vaultReachesGroups() {
        assertArrayEquals(new String[] {"default", "builder", "jailed"}, vault.getGroups());
        assertTrue(vault.playerAddGroup(null, alice, "builder"));
        assertTrue(vault.playerAddGroup(null, alice, "builder"));
        assertFalse(vault.playerAddGroup(null, alice, "owner"));
        assertTrue(vault.playerInGroup(null, alice, "BUILDER"));
        assertTrue(vault.playerInGroup(null, alice, "default"));
        assertEquals("builder", vault.getPrimaryGroup(alice));
        assertArrayEquals(new String[] {"builder", "default"}, vault.getPlayerGroups(alice));
        assertTrue(alice.hasPermission("build.place"));
        assertTrue(vault.playerRemoveGroup(alice, "builder"));
        assertFalse(vault.playerRemoveGroup(alice, "default"));
        assertFalse(alice.hasPermission("build.place"));
        assertTrue(vault.groupHas((String) null, "builder", "build.place"));
        assertFalse(vault.groupHas((String) null, "builder", "build.lava"));
        assertFalse(vault.groupAdd((String) null, "builder", "build.lava"));
    }

    @Test
    void vaultReachesPermissions() {
        assertTrue(vault.playerAdd(null, alice, "build.place"));
        assertTrue(alice.hasPermission("build.place"));
        assertTrue(vault.playerRemove(null, alice, "build.place"));
        assertFalse(alice.hasPermission("build.place"));
        assertFalse(vault.playerAdd(null, alice, "*"));
    }

    @Test
    @SuppressWarnings("deprecation")
    void aNameLeadsToWhoHasItNow() {
        run("perm add Alice builder");
        OfflinePlayer newAlice = new PlayerMock(server, "Alice", UUID.nameUUIDFromBytes(new byte[1]));
        alice.disconnect();
        server.addPlayer((PlayerMock) newAlice);
        assertFalse(vault.playerInGroup((String) null, "Alice", "builder"));
        assertNull(vault.getPrimaryGroup((String) null, "Nobody"));
    }

    private void declare(String name, PermissionDefault value, Map<String, Boolean> children) {
        server.getPluginManager().addPermission(
                new org.bukkit.permissions.Permission(name, null, value, children));
    }

    private String reload(String groups) throws IOException {
        Files.writeString(plugin.getDataFolder().toPath().resolve("groups.yml"), groups);
        String answer = run("perm reload");

        return answer.equals("The groups were read again.") ? "" : answer;
    }

    /** Runs a command of the console and returns the answer. */
    private String run(String command) {
        server.dispatchCommand(server.getConsoleSender(), command);

        return messages(server.getConsoleSender());
    }

    private static String messages(MessageTarget target) {
        List<String> lines = new ArrayList<>();

        for (var line = target.nextComponentMessage(); line != null; line = target.nextComponentMessage()) {
            lines.add(PlainTextComponentSerializer.plainText().serialize(line));
        }

        return String.join("\n", lines);
    }
}
