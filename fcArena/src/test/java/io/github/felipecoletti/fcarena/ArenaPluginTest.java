package io.github.felipecoletti.fcarena;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.FishHook;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.SplashPotion;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.entity.Wolf;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArenaPluginTest {
    private static final String PIT = "world: world, from: [9, 0, 9], to: [0, 9, 0], arrival: [5, 20, 5, 0, 0]";
    private static final String DUEL = "world: world, from: [20, 0, 0], to: [29, 9, 9], arrival: [22, 1, 5, 0, 0], "
            + "guest-arrival: [28, 1, 5, 180, 0]";

    private ServerMock server;
    private WorldMock world;
    private ArenaPlugin plugin;
    private PlayerMock alice;
    private PlayerMock bob;

    @BeforeEach
    void startServer() throws IOException {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        plugin = MockBukkit.load(ArenaPlugin.class);
        alice = server.addPlayer("Alice");
        bob = server.addPlayer("Bob");
        Files.writeString(plugin.getDataFolder().toPath().resolve("arenas.yml"),
                "pit: {" + PIT + "}\nduel: {" + DUEL + "}");
        server.dispatchCommand(server.getConsoleSender(), "arena reload");
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void playersFightOnlyInsideAPublicArena() {
        at(alice, 5);
        at(bob, 15);
        assertFalse(hits(alice, alice, bob));
        assertEquals("You can't hurt other players here.", message(alice));
        assertFalse(hits(bob, bob, alice));
        at(bob, 6);
        assertTrue(hits(alice, alice, bob));

        // The area of an arena by invitation, without a match.
        at(alice, 22);
        at(bob, 23);
        assertFalse(hits(alice, alice, bob));
    }

    @Test
    void arrowsPetsAndTntAreOfSomeone() {
        at(alice, 15);
        at(bob, 15);
        Arrow arrow = world.spawn(alice.getLocation(), Arrow.class);
        arrow.setShooter(alice);
        Wolf wolf = world.spawn(alice.getLocation(), Wolf.class);
        assertTrue(hits(wolf, null, bob));
        wolf.setOwner(alice);
        assertFalse(hits(arrow, null, bob));
        assertFalse(hits(wolf, null, bob));
        // What the game says of TNT: the entity is not the player's, but the damage is.
        assertFalse(hits(world.spawn(alice.getLocation(), Wolf.class), alice, bob));
        assertTrue(hits(alice, alice, alice));
    }

    @Test
    void harmfulPotionsReachOnlyWhoMayFight() {
        PlayerMock carol = server.addPlayer("Carol");
        at(alice, 5);
        at(bob, 6);
        at(carol, 15);
        assertEquals(List.of(1.0, 0.0), splash(PotionType.HARMING, bob, carol));
        assertEquals(List.of(1.0, 1.0), splash(PotionType.HEALING, bob, carol));
        assertEquals(List.of(bob), cloud(PotionType.POISON, bob, carol));
        assertEquals(List.of(bob, carol), cloud(PotionType.HEALING, bob, carol));
    }

    @Test
    void aFishingRodPullsOnlyWhoMayFight() {
        at(alice, 5);
        at(bob, 6);
        assertTrue(fishes(bob));
        at(bob, 15);
        assertFalse(fishes(bob));
        assertTrue(fishes(world.spawn(bob.getLocation(), Wolf.class)));
    }

    @Test
    void aHitLandsBothAndHoldsThemInTheArena() {
        at(alice, 5);
        at(bob, 6);
        alice.setAllowFlight(true);
        bob.setAllowFlight(true);
        assertTrue(leaves(alice, TeleportCause.PLUGIN));
        hits(alice, alice, bob);
        assertFalse(alice.getAllowFlight() || bob.getAllowFlight());
        assertFalse(leaves(alice, TeleportCause.PLUGIN));
        assertFalse(leaves(bob, TeleportCause.COMMAND));
        assertTrue(leaves(bob, TeleportCause.ENDER_PEARL));
        at(bob, 15);
        assertTrue(leaves(bob, TeleportCause.COMMAND));
    }

    @Test
    void whoDiesInAnArenaKeepsTheirItems() {
        at(alice, 5);
        assertTrue(keepsItems(alice));
        at(alice, 15);
        assertFalse(keepsItems(alice));
    }

    @Test
    void explainsWhatCannotBeDone() {
        assertEquals("duel is by invitation. Use /arena invite player duel.", run("arena duel"));
        assertEquals("pit is open to all. Go there with /arena pit.", run("arena invite Bob pit"));
        assertEquals("You can't invite yourself.", run("arena invite Alice duel"));
        assertEquals("Carol is not online.", run("arena invite Carol duel"));
        assertEquals("There is no arena x.", run("arena x"));
        assertEquals("Bob has not invited you or the invitation is over.", run("arena accept Bob"));
        assertEquals("You invited Bob to fight in duel.", run("arena invite Bob duel"));
        assertEquals("Alice invited you to fight in duel. Accept within a minute with /arena accept Alice.",
                message(bob));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "arrival: [22, 1, 5, 0, 0]|arrival: [22, 12, 5, 0, 0]|must be inside it",
        "guest-arrival: [28|guest-arrival: [30|must be inside it",
        "guest-arrival|guest|which is none of arrival, from, guest-arrival, to, world",
        "from: [20|from: [9|a and b overlap"
    })
    void saysWhatIsWrongWithTheFile(String right, String wrong, String reason) {
        assertTrue(DUEL.contains(right));
        String text = "a: {" + PIT + "}\nb: {" + DUEL.replace(right, wrong) + "}";
        String message = assertThrows(IllegalArgumentException.class, () -> ArenaFile.parse(text)).getMessage();
        assertTrue(message.contains(reason), message);
    }

    @Test
    void refusesANameThatIsAnAction() {
        assertThrows(IllegalArgumentException.class, () -> ArenaFile.parse("invite: {" + PIT + "}"));
    }

    // Only the server should create this event, and here the test is in its place.
    @SuppressWarnings({"deprecation", "removal"})
    private boolean hits(Entity direct, Player behind, PlayerMock victim) {
        DamageSource.Builder source = DamageSource.builder(DamageType.PLAYER_ATTACK);

        if (behind != null) {
            source.withCausingEntity(behind).withDirectEntity(direct);
        }

        return new EntityDamageByEntityEvent(direct, victim, DamageCause.ENTITY_ATTACK, source.build(), 1).callEvent();
    }

    /** How strongly a potion that Alice threw reaches each player. */
    private List<Double> splash(PotionType type, PlayerMock... players) {
        ThrownPotion potion = world.spawn(alice.getLocation(), SplashPotion.class);
        potion.setShooter(alice);
        ItemStack item = new ItemStack(Material.SPLASH_POTION);
        // Not as the base of the potion, which the simulated server leaves out of its effects.
        item.editMeta(PotionMeta.class, meta ->
                type.getPotionEffects().forEach(effect -> meta.addCustomEffect(effect, true)));
        potion.setItem(item);
        Map<LivingEntity, Double> reached = new HashMap<>();
        List.of(players).forEach(player -> reached.put(player, 1.0));
        PotionSplashEvent event = new PotionSplashEvent(potion, null, null, null, reached);
        event.callEvent();

        return Stream.of(players).map(event::getIntensity).toList();
    }

    /** The players that a cloud of a potion that Alice threw reaches. */
    private List<LivingEntity> cloud(PotionType type, PlayerMock... players) {
        AreaEffectCloud cloud = world.spawn(alice.getLocation(), AreaEffectCloud.class);
        cloud.setSource(alice);
        cloud.setBasePotionType(type);
        AreaEffectCloudApplyEvent event = new AreaEffectCloudApplyEvent(cloud, new ArrayList<>(List.of(players)));
        event.callEvent();

        return event.getAffectedEntities();
    }

    private boolean fishes(Entity caught) {
        FishHook hook = world.spawn(alice.getLocation(), FishHook.class);

        return new PlayerFishEvent(alice, caught, hook, PlayerFishEvent.State.CAUGHT_ENTITY).callEvent();
    }

    private boolean leaves(PlayerMock player, TeleportCause cause) {
        return new PlayerTeleportEvent(player, player.getLocation(), new Location(world, 90, 5, 5), cause).callEvent();
    }

    private static boolean keepsItems(PlayerMock player) {
        List<ItemStack> drops = new ArrayList<>(List.of(new ItemStack(Material.DIAMOND)));
        PlayerDeathEvent event = new PlayerDeathEvent(player, DamageSource.builder(DamageType.LAVA).build(), drops, 5,
                Component.empty(), false);
        event.callEvent();
        assertEquals(event.getKeepInventory(), drops.isEmpty(), "never both kept and dropped");

        return event.getKeepInventory();
    }

    private void at(PlayerMock player, int x) {
        player.setLocation(new Location(world, x, 5, 5));
    }

    private String run(String command) {
        alice.performCommand(command);

        return message(alice);
    }

    private static String message(PlayerMock player) {
        return PlainTextComponentSerializer.plainText().serialize(player.nextComponentMessage());
    }
}
