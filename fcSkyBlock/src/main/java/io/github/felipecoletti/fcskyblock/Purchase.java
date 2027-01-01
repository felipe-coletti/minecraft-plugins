package io.github.felipecoletti.fcskyblock;

import io.github.felipecoletti.fcskyblock.domain.Expansions;
import io.github.felipecoletti.fcskyblock.domain.Island;
import io.github.felipecoletti.fcskyblock.domain.Islands;
import io.github.felipecoletti.fcskyblock.domain.Offer;
import io.github.felipecoletti.fcskyblock.domain.Outcome;
import io.github.felipecoletti.fcskyblock.world.Outline;
import io.github.felipecoletti.libraries.messages.Messages;
import io.github.felipecoletti.libraries.money.Money;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

import java.math.BigDecimal;

/** {@code /island buy}: shows the chunk ahead of the player and its price, and buys it once they confirm. */
final class Purchase {
    private final String world;
    private final Islands islands;
    private final Expansions expansions;
    private final Money money;
    private final Outline outline;
    private final Messages messages;

    /** {@code money} is null on a server without Vault. */
    Purchase(String world, Islands islands, Expansions expansions, Money money, Outline outline, Messages messages) {
        this.world = world;
        this.islands = islands;
        this.expansions = expansions;
        this.money = money;
        this.outline = outline;
        this.messages = messages;
    }

    void look(Player player) {
        if (isWithoutEconomy(player)) {
            return;
        }

        if (!player.getWorld().getName().equals(world)) {
            fail(player, Outcome.NOT_ON_ISLAND);
            return;
        }

        BlockFace facing = player.getFacing();
        Outcome outcome = expansions.look(player.getUniqueId(), player.getLocation().getBlockX(),
                player.getLocation().getBlockZ(), facing.getModX(), facing.getModZ());

        if (outcome != Outcome.DONE) {
            fail(player, outcome);
            return;
        }

        Offer offer = expansions.offer(player.getUniqueId()).orElseThrow();
        Island island = islands.of(player.getUniqueId()).orElseThrow();
        outline.show(player, island.cell(), offer.plot());
        messages.send(player, "chunk-offer", price(offer.price()));
    }

    void confirm(Player player) {
        if (isWithoutEconomy(player)) {
            return;
        }

        Outcome outcome = expansions.buy(player.getUniqueId(), money.wallet(player));

        if (outcome != Outcome.DONE) {
            fail(player, outcome);
            return;
        }

        Island island = islands.of(player.getUniqueId()).orElseThrow();
        player.getServer().getOnlinePlayers().stream()
                .filter(online -> island.has(online.getUniqueId()))
                .forEach(online -> messages.send(online, "chunk-bought", Messages.value("player", player.getName())));
    }

    private boolean isWithoutEconomy(Player player) {
        if (money != null && !money.isMissing()) {
            return false;
        }

        messages.send(player, "no-economy");

        return true;
    }

    private void fail(Player player, Outcome outcome) {
        switch (outcome) {
            case NO_ISLAND -> messages.send(player, "no-island");
            case NOT_ON_ISLAND -> messages.send(player, "not-on-island");
            case AT_LIMIT -> messages.send(player, "at-limit");
            case NO_OFFER -> messages.send(player, "no-offer");
            case CANNOT_AFFORD -> messages.send(player, "cannot-afford",
                    price(expansions.offer(player.getUniqueId()).orElseThrow().price()),
                    Messages.value("balance", money.format(money.balance(player))));
            case PAYMENT_FAILED -> messages.send(player, "payment-failed");
            default -> throw new IllegalArgumentException("Not a failure of a purchase: " + outcome);
        }
    }

    private TagResolver price(BigDecimal price) {
        return Messages.value("price", money.format(price));
    }
}
