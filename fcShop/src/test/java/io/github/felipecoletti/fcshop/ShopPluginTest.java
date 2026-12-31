package io.github.felipecoletti.fcshop;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.server.ServerLoadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.ServicePriority;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.MessageTarget;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The plugin as a player meets it, on a simulated server. */
class ShopPluginTest {
    private static final int COBBLESTONE = 0;
    private static final int GEM = 1;

    private final FakeEconomy economy = new FakeEconomy();
    private ServerMock server;
    private Plugin vault;
    private ShopPlugin plugin;
    private PlayerMock alice;

    @BeforeEach
    void startServer() throws IOException {
        server = MockBukkit.mock();
        vault = MockBukkit.createMockPlugin("Vault");
        server.getServicesManager().register(Economy.class, economy.asVault(), vault, ServicePriority.Normal);
        plugin = MockBukkit.load(ShopPlugin.class);
        alice = server.addPlayer("Alice");
        economy.balance = 100;
        reload("""
                items:
                  cobblestone: { buy: 2, sell: 0.5 }
                  diamond: { sell: 10 }
                multipliers: { miner: 1.5, king: 2 }
                """);
    }

    @AfterEach
    void stopServer() {
        MockBukkit.unmock();
    }

    @Test
    void sellsAllThatIsPlain() {
        ItemStack named = new ItemStack(Material.DIAMOND, 5);
        named.editMeta(meta -> meta.displayName(Component.text("Mine")));
        ItemStack enchanted = new ItemStack(Material.DIAMOND);
        enchanted.addUnsafeEnchantment(Enchantment.UNBREAKING, 1);
        alice.getInventory().addItem(new ItemStack(Material.COBBLESTONE, 100), new ItemStack(Material.DIAMOND, 2),
                new ItemStack(Material.DIRT, 3), named, enchanted);
        alice.performCommand("sell all");
        assertEquals("You sold 102 items for $70.0.", message(alice));
        assertEquals(170, economy.balance);
        assertEquals(0, count(Material.COBBLESTONE));
        assertEquals(3, count(Material.DIRT));
        assertEquals(6, count(Material.DIAMOND));
        alice.performCommand("sell all");
        assertTrue(message(alice).startsWith("You have nothing to sell."));
    }

    @Test
    void sellsOnlyTheHand() {
        alice.getInventory().setItem(0, new ItemStack(Material.COBBLESTONE, 10));
        alice.getInventory().setItem(1, new ItemStack(Material.COBBLESTONE, 7));
        alice.performCommand("sell hand");
        assertEquals(105, economy.balance);
        assertEquals(7, count(Material.COBBLESTONE));
        alice.performCommand("sell hand");
        assertEquals(105, economy.balance);
    }

    @Test
    void theHighestMultiplierCountsAndOperatorsHaveNone() {
        alice.getInventory().addItem(new ItemStack(Material.DIAMOND, 3));
        alice.setOp(true);
        alice.performCommand("sell hand");
        assertEquals(130, economy.balance);
        alice.addAttachment(plugin, "fcshop.multiplier.miner", true);
        alice.addAttachment(plugin, "fcshop.multiplier.king", true);
        alice.getInventory().addItem(new ItemStack(Material.DIAMOND));
        alice.performCommand("sell hand");
        assertEquals(150, economy.balance);
    }

    @Test
    void returnsTheItemsWhenThePaymentIsRefused() {
        alice.getInventory().addItem(new ItemStack(Material.COBBLESTONE, 100));
        economy.refuses = true;
        alice.performCommand("sell all");
        assertEquals("The trade failed and nothing changed.", message(alice));
        assertEquals(100, count(Material.COBBLESTONE));
    }

    @Test
    void sellsNothingInCreativeMode() {
        alice.setGameMode(GameMode.CREATIVE);
        alice.getInventory().addItem(new ItemStack(Material.DIAMOND, 64));
        alice.performCommand("sell all");
        alice.performCommand("sell hand");
        click(GEM, ClickType.RIGHT);
        assertEquals(100, economy.balance);
        assertEquals(64, count(Material.DIAMOND));
    }

    @Test
    void clicksTrade() {
        click(COBBLESTONE, ClickType.LEFT);
        assertEquals(98, economy.balance);
        assertEquals(1, count(Material.COBBLESTONE));
        click(COBBLESTONE, ClickType.RIGHT);
        assertEquals(98.5, economy.balance);
        click(COBBLESTONE, ClickType.SHIFT_LEFT);
        assertEquals(98.5, economy.balance);
        assertEquals(0, count(Material.COBBLESTONE));
        economy.balance = 200;
        click(COBBLESTONE, ClickType.SHIFT_LEFT);
        click(COBBLESTONE, ClickType.LEFT);
        assertEquals(70, economy.balance);
        click(COBBLESTONE, ClickType.SHIFT_RIGHT);
        assertEquals(1, count(Material.COBBLESTONE));
        click(GEM, ClickType.LEFT);
        assertEquals(0, count(Material.DIAMOND));
        assertEquals(102, economy.balance);
    }

    @Test
    void doesNotChargeWithoutSpace() {
        for (int slot = 0; slot < 36; slot++) {
            alice.getInventory().setItem(slot, new ItemStack(Material.DIRT, 64));
        }

        alice.getInventory().setItem(20, new ItemStack(Material.COBBLESTONE, 63));
        click(COBBLESTONE, ClickType.LEFT);
        click(COBBLESTONE, ClickType.LEFT);
        assertEquals(98, economy.balance);
        assertEquals(64, count(Material.COBBLESTONE));
        assertTrue(alice.getInventory().getItemInOffHand().isEmpty());
    }

    @Test
    void nobodyTakesNorPutsItemsInTheMenu() {
        alice.getInventory().setItem(20, new ItemStack(Material.DIAMOND));
        alice.performCommand("shop");

        for (ClickType click : ClickType.values()) {
            assertTrue(clickOpen(20, click).isCancelled(), click.name());
        }

        for (ClickType click : new ClickType[] {ClickType.NUMBER_KEY, ClickType.DROP, ClickType.CONTROL_DROP,
            ClickType.SWAP_OFFHAND, ClickType.DOUBLE_CLICK, ClickType.MIDDLE}) {
            assertTrue(clickOpen(COBBLESTONE, click).isCancelled());
        }

        assertEquals(100, economy.balance);
    }

    @Test
    void closesTheMenuWhenPricesChangeOrThePluginStops() throws IOException {
        alice.performCommand("shop");
        reload("items: { dirt: { buy: 1 } }");
        assertFalse(isInShop());
        alice.performCommand("shop");
        assertTrue(isInShop());
        server.getPluginManager().disablePlugin(plugin);
        assertFalse(isInShop());
    }

    @Test
    void turnsPages() throws IOException {
        String items = Arrays.stream(Material.values())
                .filter(material -> !material.name().startsWith("LEGACY_") && material.isItem() && !material.isAir())
                .limit(50)
                .map(material -> "  " + material.getKey().getKey() + ": { buy: 1 }")
                .collect(Collectors.joining("\n"));
        reload("items:\n" + items);
        alice.performCommand("shop");
        assertEquals(46, filled());
        clickOpen(53, ClickType.LEFT);
        assertEquals(6, filled());
        clickOpen(45, ClickType.LEFT);
        assertEquals(46, filled());
        assertEquals(100, economy.balance);
    }

    @Test
    void aWrongFileKeepsThePrices() throws IOException {
        String answer = reload("items: { diamond: { buy: 1, sell: 2 } }");
        assertEquals("Nothing changed. In prices.yml, diamond sells for more than it costs", answer);
        alice.getInventory().addItem(new ItemStack(Material.DIAMOND));
        alice.performCommand("sell all");
        assertEquals(110, economy.balance);
    }

    @Test
    void turnsItselfOffWithoutAnEconomy() {
        server.getServicesManager().unregisterAll(vault);
        server.getPluginManager().callEvent(new ServerLoadEvent(ServerLoadEvent.LoadType.STARTUP));
        assertFalse(plugin.isEnabled());
    }

    private void click(int slot, ClickType click) {
        alice.performCommand("shop");
        InventoryClickEvent event = clickOpen(slot, click);
        assertTrue(event.isCancelled());
        assertInstanceOf(Menu.class, event.getInventory().getHolder());
    }

    /** Clicks in what is open. The slots of the player come after those of the menu. */
    private InventoryClickEvent clickOpen(int slot, ClickType click) {
        InventoryClickEvent event = new InventoryClickEvent(alice.getOpenInventory(), InventoryType.SlotType.CONTAINER,
                slot, click, InventoryAction.UNKNOWN);
        server.getPluginManager().callEvent(event);

        return event;
    }

    private boolean isInShop() {
        Inventory top = alice.getOpenInventory().getTopInventory();

        return top != null && top.getHolder() instanceof Menu;
    }

    private int filled() {
        Inventory top = alice.getOpenInventory().getTopInventory();

        return (int) IntStream.range(0, top.getSize()).filter(slot -> top.getItem(slot) != null).count();
    }

    private int count(Material material) {
        return alice.getInventory().all(material).values().stream().mapToInt(ItemStack::getAmount).sum();
    }

    private String reload(String prices) throws IOException {
        Files.writeString(plugin.getDataFolder().toPath().resolve("prices.yml"), prices);
        server.dispatchCommand(server.getConsoleSender(), "shop reload");

        return message(server.getConsoleSender());
    }

    private static String message(MessageTarget target) {
        return PlainTextComponentSerializer.plainText().serialize(target.nextComponentMessage());
    }
}
