package io.github.felipecoletti.fcshop;

import io.github.felipecoletti.fcshop.domain.Price;
import io.github.felipecoletti.fcshop.server.PlayerBag;
import io.github.felipecoletti.libraries.messages.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** A page of the shop, open for one player. Its items are only pictures: nobody takes them. */
final class Menu implements InventoryHolder {
    private static final int COLUMNS = 9;
    private static final int PAGE = 5 * COLUMNS;
    private static final int PREVIOUS = PAGE;
    private static final int NEXT = PAGE + COLUMNS - 1;

    private final Server server;
    private final Player player;
    private final Trades trades;
    private final Messages messages;
    private final int page;
    private final List<String> items;
    private final int pages;
    private final Inventory inventory;

    Menu(Server server, Player player, Trades trades, Messages messages, int page) {
        this.server = server;
        this.player = player;
        this.trades = trades;
        this.messages = messages;
        this.page = page;

        List<String> all = List.copyOf(trades.prices().items().keySet());
        items = all.subList(page * PAGE, Math.min(all.size(), (page + 1) * PAGE));
        pages = Math.ceilDiv(all.size(), PAGE);
        int size = pages > 1 ? PAGE + COLUMNS : Math.ceilDiv(items.size(), COLUMNS) * COLUMNS;
        inventory = server.createInventory(this, size, messages.read("menu-title"));

        for (int slot = 0; slot < items.size(); slot++) {
            inventory.setItem(slot, picture(items.get(slot)));
        }

        if (page > 0) {
            inventory.setItem(PREVIOUS, arrow("menu-previous"));
        }

        if (page < pages - 1) {
            inventory.setItem(NEXT, arrow("menu-next"));
        }
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    void click(int slot, ClickType click) {
        if (slot < items.size()) {
            trade(items.get(slot), click);
        } else if (slot == PREVIOUS && page > 0) {
            turnTo(page - 1);
        } else if (slot == NEXT && page < pages - 1) {
            turnTo(page + 1);
        }
    }

    private void trade(String item, ClickType click) {
        int stack = PlayerBag.material(item).getMaxStackSize();

        // Not the default case: the game also sends a DOUBLE_CLICK after two clicks that already counted.
        switch (click) {
            case LEFT -> trades.buy(player, item, 1);
            case SHIFT_LEFT -> trades.buy(player, item, stack);
            case RIGHT -> sell(item, 1);
            case SHIFT_RIGHT -> sell(item, stack);
            default -> {
            }
        }
    }

    private void sell(String item, int limit) {
        if (player.hasPermission("fcshop.sell")) {
            trades.sell(player, item, limit);
        }
    }

    private void turnTo(int other) {
        player.openInventory(new Menu(server, player, trades, messages, other).getInventory());
    }

    private ItemStack picture(String item) {
        Price price = trades.prices().items().get(item);
        Optional<BigDecimal> sell = price.sell().map(amount -> trades.withMultiplier(player, amount));
        List<Component> lines = new ArrayList<>();
        price.buy().ifPresent(amount -> lines.add(line("menu-buy", amount)));
        sell.ifPresent(amount -> lines.add(line("menu-sell", amount)));
        lines.add(upright(messages.read("menu-help")));

        ItemStack picture = new ItemStack(PlayerBag.material(item));
        picture.editMeta(meta -> meta.lore(lines));

        return picture;
    }

    private Component line(String key, BigDecimal amount) {
        return upright(messages.read(key, Messages.value("price", trades.format(amount))));
    }

    private ItemStack arrow(String key) {
        ItemStack arrow = new ItemStack(Material.ARROW);
        arrow.editMeta(meta -> meta.displayName(upright(messages.read(key))));

        return arrow;
    }

    // The game writes these texts in italics unless told otherwise.
    private static Component upright(Component text) {
        return text.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }
}
