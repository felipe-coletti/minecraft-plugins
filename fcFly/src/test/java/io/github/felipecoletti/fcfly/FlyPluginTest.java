package io.github.felipecoletti.fcfly;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlyPluginTest {
    private ServerMock server;
    private FlyPlugin plugin;
    private PlayerMock alice;

    @BeforeEach
    void startServer() {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(FlyPlugin.class);
        alice = server.addPlayer("Alice");
        alice.addAttachment(plugin, "fcfly.fly", true);
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void turnsFlightOnAndOff() {
        alice.performCommand("fly");
        assertTrue(alice.getAllowFlight());
        assertEquals("§aYou can fly now.", alice.nextMessage());

        alice.setFlying(true);
        alice.performCommand("fly");
        assertFalse(alice.getAllowFlight());
        assertFalse(alice.isFlying());
        assertEquals("§7You can no longer fly.", alice.nextMessage());
    }

    @Test
    void refusesWhoHasNoPermission() {
        PlayerMock bob = server.addPlayer("Bob");
        bob.performCommand("fly");
        assertFalse(bob.getAllowFlight());
    }

    @Test
    void refusesTheConsole() {
        ConsoleCommandSenderMock console = server.getConsoleSender();
        server.dispatchCommand(console, "fly");
        assertEquals("§cOnly players can use this command.", console.nextMessage());
    }

    @Test
    void anEmptyMessageIsNotSent() {
        plugin.getConfig().set("messages.enabled", "");
        alice.performCommand("fly");
        assertTrue(alice.getAllowFlight());
        assertNull(alice.nextMessage());
    }
}
