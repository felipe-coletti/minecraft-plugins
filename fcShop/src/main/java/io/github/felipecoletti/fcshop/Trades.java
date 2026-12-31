package io.github.felipecoletti.fcshop;

import io.github.felipecoletti.fcshop.domain.Prices;
import io.github.felipecoletti.fcshop.domain.Receipt;
import io.github.felipecoletti.fcshop.domain.Shop;
import io.github.felipecoletti.fcshop.server.Multipliers;
import io.github.felipecoletti.fcshop.server.PlayerBag;
import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.money.Money;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.math.BigDecimal;

/** Trades with a player and tells them what came of it. */
final class Trades {
    private final Shop shop;
    private final Money money;
    private final Messages messages;

    Trades(Shop shop, Money money, Messages messages) {
        this.shop = shop;
        this.money = money;
        this.messages = messages;
    }

    Prices prices() {
        return shop.prices();
    }

    /** What the player receives for one item with this price. */
    BigDecimal withMultiplier(Player player, BigDecimal price) {
        return price.multiply(multiplier(player));
    }

    String format(BigDecimal amount) {
        return money.format(amount);
    }

    void buy(Player player, String item, int amount) {
        Receipt receipt = shop.buy(item, amount, money.wallet(player), PlayerBag.all(player.getInventory()));
        tell(player, receipt, "bought", name(PlayerBag.material(item)));
    }

    void sell(Player player, String item, int limit) {
        if (maySell(player)) {
            Receipt receipt = shop.sell(item, limit, multiplier(player), money.wallet(player),
                    PlayerBag.all(player.getInventory()));
            tell(player, receipt, "sold", name(PlayerBag.material(item)));
        }
    }

    void sellHand(Player player) {
        Material material = player.getInventory().getItemInMainHand().getType();

        if (maySell(player)) {
            Receipt receipt = shop.sell(material.getKey().getKey(), Integer.MAX_VALUE, multiplier(player),
                    money.wallet(player), PlayerBag.hand(player.getInventory()));
            tell(player, receipt, "sold", name(material));
        }
    }

    void sellAll(Player player) {
        if (maySell(player)) {
            Receipt receipt = shop.sell(prices().items().keySet(), multiplier(player), money.wallet(player),
                    PlayerBag.all(player.getInventory()));
            tell(player, receipt, "sold-all", Component.empty());
        }
    }

    // In creative mode, items come from nowhere.
    private boolean maySell(Player player) {
        boolean may = player.getGameMode() != GameMode.CREATIVE;

        if (!may) {
            messages.send(player, "creative");
        }

        return may;
    }

    private BigDecimal multiplier(Player player) {
        return Multipliers.of(player, prices().multipliers());
    }

    private void tell(Player player, Receipt receipt, String done, Component item) {
        String message = switch (receipt.outcome()) {
            case DONE -> done;
            case NOT_TRADED -> "not-traded";
            case NOTHING_TO_SELL -> "nothing-to-sell";
            case WORTH_NOTHING -> "worth-nothing";
            case NO_SPACE -> "no-space";
            case INSUFFICIENT_FUNDS -> "insufficient-funds";
            case FAILED -> "failed";
        };
        TagResolver name = Placeholder.component("item", item);
        messages.send(player, message, name, Messages.value("amount", String.valueOf(receipt.amount())),
                Messages.value("total", format(receipt.total())));
    }

    /** Each player reads it in the language of their game. */
    private static Component name(Material material) {
        return Component.translatable(material);
    }
}
